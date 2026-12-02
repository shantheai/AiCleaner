package com.example.scanner

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.core.graphics.scale
import androidx.core.net.toUri
import com.example.domain.model.ScannedFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.tensorflow.lite.DataType
import org.tensorflow.lite.Interpreter
import java.io.Closeable
import java.io.File
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.MappedByteBuffer
import java.nio.channels.FileChannel
import java.util.Locale

data class PhotoAiClassification(
    val rawLabel: String,
    val smartCategory: String,
    val confidencePercent: Int,
    val usedTFLiteModel: Boolean
)

/**
 * 100% On-Device TensorFlow Lite Image Classifier backed by bundled pre-trained
 * MobileNet V1 (`mobilenet_v1_1.0_224_quant.tflite`) and 1,001 ImageNet labels.
 *
 * - Loads model via memory-mapped `MappedByteBuffer` (uncompressed asset) for low RAM footprint.
 * - Downsamples every input image strictly to 224x224 using `BitmapFactory.Options.inSampleSize`
 *   and immediately recycles temporary bitmaps to prevent OOM on 4K photos.
 * - Thread-safe lazy initialization with graceful try/catch fallback if a file cannot be decoded
 *   or assets are absent (e.g., pure-JVM unit tests).
 */
class TFLitePhotoClassifier(
    private val context: Context
) : Closeable {

    private val appContext = context.applicationContext
    private val lock = Any()

    @Volatile
    private var interpreter: Interpreter? = null
    @Volatile
    private var labels: List<String> = emptyList()
    @Volatile
    private var initialized: Boolean = false
    @Volatile
    private var modelAvailable: Boolean = false
    @Volatile
    private var usingCustomSafModel: Boolean = false

    val isModelLoaded: Boolean
        get() = isModelReady()

    val activeModelDisplayName: String
        get() {
            ensureInitialized()
            return when {
                !modelAvailable -> "Native Heuristic Fallback"
                usingCustomSafModel -> "Custom SAF TFLite Model"
                else -> "Bundled MobileNet V1 (Quantized)"
            }
        }

    private var inputWidth: Int = DEFAULT_INPUT_SIZE
    private var inputHeight: Int = DEFAULT_INPUT_SIZE
    private var inputDataType: DataType = DataType.UINT8
    private var outputDataType: DataType = DataType.UINT8
    private var outputClasses: Int = 1001

    fun isModelReady(): Boolean {
        ensureInitialized()
        return modelAvailable
    }

    /**
     * Hot-swaps the active TensorFlow Lite model after a user imports a custom `.tflite` or
     * `.txt` label pack via Android SAF (or resets back to the bundled default).
     */
    fun reloadModel(): Boolean {
        synchronized(lock) {
            try {
                interpreter?.close()
            } catch (_: Exception) {
            }
            interpreter = null
            labels = emptyList()
            modelAvailable = false
            usingCustomSafModel = false
            initialized = false
        }
        return isModelReady()
    }

    private fun ensureInitialized() {
        if (initialized) return
        synchronized(lock) {
            if (initialized) return
            val options = Interpreter.Options().apply {
                setNumThreads(Runtime.getRuntime().availableProcessors().coerceIn(2, 4))
            }

            // 1. Prefer a validated user-imported SAF custom model if present
            val customModelFile = File(File(appContext.filesDir, OfflineUpdateManager.UPDATES_DIR_NAME), OfflineUpdateKind.TFLITE_MODEL.targetFileName)
            val customLabelsFile = File(File(appContext.filesDir, OfflineUpdateManager.UPDATES_DIR_NAME), OfflineUpdateKind.TFLITE_LABELS.targetFileName)

            val loadedCustom = if (customModelFile.isFile && customModelFile.length() > 16L) {
                try {
                    val customBuffer = loadMappedDiskFile(customModelFile)
                    val interp = Interpreter(customBuffer, options)
                    configureInterpreterMetadata(interp)
                    labels = if (customLabelsFile.isFile && customLabelsFile.length() > 0L) {
                        readLabelsFromFile(customLabelsFile)
                    } else {
                        readBundledLabels()
                    }
                    interpreter = interp
                    modelAvailable = true
                    usingCustomSafModel = true
                    true
                } catch (_: Throwable) {
                    false
                }
            } else {
                false
            }

            // 2. Fall back seamlessly to bundled pre-trained MobileNet V1 asset
            if (!loadedCustom) {
                try {
                    val modelBuffer = loadMappedAssetFile(MODEL_ASSET_NAME)
                    val interp = Interpreter(modelBuffer, options)
                    configureInterpreterMetadata(interp)
                    labels = if (customLabelsFile.isFile && customLabelsFile.length() > 0L) {
                        readLabelsFromFile(customLabelsFile)
                    } else {
                        readBundledLabels()
                    }
                    interpreter = interp
                    modelAvailable = true
                    usingCustomSafModel = false
                } catch (_: Throwable) {
                    // Graceful fallback if asset is missing or native library unavailable in JVM tests
                    interpreter = null
                    modelAvailable = false
                    usingCustomSafModel = false
                }
            }
            initialized = true
        }
    }

    private fun configureInterpreterMetadata(interp: Interpreter) {
        val inTensor = interp.getInputTensor(0)
        val inShape = inTensor.shape() // [1, H, W, 3]
        if (inShape.size >= 4) {
            inputHeight = inShape[1].coerceAtLeast(1)
            inputWidth = inShape[2].coerceAtLeast(1)
        }
        inputDataType = inTensor.dataType()

        val outTensor = interp.getOutputTensor(0)
        val outShape = outTensor.shape() // [1, numClasses]
        outputClasses = outShape.lastOrNull()?.coerceAtLeast(1) ?: 1001
        outputDataType = outTensor.dataType()
    }

    private fun readBundledLabels(): List<String> = try {
        appContext.assets.open(LABELS_ASSET_NAME).bufferedReader().useLines { lines ->
            lines.map { it.trim() }.filter { it.isNotEmpty() }.toList()
        }
    } catch (_: Exception) {
        emptyList()
    }

    private fun readLabelsFromFile(file: File): List<String> = try {
        file.bufferedReader().useLines { lines ->
            lines.map { it.trim() }.filter { it.isNotEmpty() }.toList()
        }
    } catch (_: Exception) {
        emptyList()
    }

    private fun loadMappedDiskFile(file: File): MappedByteBuffer {
        return FileInputStream(file).use { inputStream ->
            inputStream.channel.map(FileChannel.MapMode.READ_ONLY, 0L, file.length())
        }
    }

    private fun loadMappedAssetFile(assetName: String): MappedByteBuffer {
        val afd = appContext.assets.openFd(assetName)
        return afd.use { descriptor ->
            FileInputStream(descriptor.fileDescriptor).use { inputStream ->
                inputStream.channel.map(
                    FileChannel.MapMode.READ_ONLY,
                    descriptor.startOffset,
                    descriptor.declaredLength
                )
            }
        }
    }

    suspend fun classifyScannedFile(file: ScannedFile): PhotoAiClassification? = withContext(Dispatchers.Default) {
        ensureInitialized()
        if (!modelAvailable) {
            return@withContext fallbackHeuristic(file)
        }
        val bitmap = decodeDownsampledBitmap(file) ?: return@withContext fallbackHeuristic(file)
        try {
            classifyBitmap(bitmap) ?: fallbackHeuristic(file)
        } catch (_: Throwable) {
            fallbackHeuristic(file)
        } finally {
            if (!bitmap.isRecycled) bitmap.recycle()
        }
    }

    fun classifyBitmap(sourceBitmap: Bitmap): PhotoAiClassification? {
        ensureInitialized()
        val interp = interpreter ?: return null
        val scaled = if (sourceBitmap.width == inputWidth && sourceBitmap.height == inputHeight) {
            sourceBitmap
        } else {
            sourceBitmap.scale(inputWidth, inputHeight)
        }
        try {
            val inputBuffer = bitmapToInputBuffer(scaled, inputWidth, inputHeight, inputDataType)
            val result = synchronized(lock) {
                val activeInterp = interpreter ?: return null
                when (outputDataType) {
                    DataType.UINT8 -> {
                        val output = Array(1) { ByteArray(outputClasses) }
                        activeInterp.run(inputBuffer, output)
                        decodeQuantizedTopPrediction(output[0], labels)
                    }
                    else -> {
                        val output = Array(1) { FloatArray(outputClasses) }
                        activeInterp.run(inputBuffer, output)
                        decodeFloatTopPrediction(output[0], labels)
                    }
                }
            }
            return result
        } catch (_: Throwable) {
            return null
        } finally {
            if (scaled !== sourceBitmap && !scaled.isRecycled) {
                scaled.recycle()
            }
        }
    }

    private fun decodeDownsampledBitmap(file: ScannedFile): Bitmap? {
        return try {
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            openStreamForFile(file)?.use { BitmapFactory.decodeStream(it, null, boundsOpts) }
            if (boundsOpts.outWidth <= 0 || boundsOpts.outHeight <= 0) return null

            var sampleSize = 1
            while ((boundsOpts.outWidth / sampleSize) >= inputWidth * 2 &&
                (boundsOpts.outHeight / sampleSize) >= inputHeight * 2
            ) {
                sampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            openStreamForFile(file)?.use { BitmapFactory.decodeStream(it, null, decodeOpts) }
        } catch (_: Throwable) {
            null
        }
    }

    private fun openStreamForFile(file: ScannedFile) = try {
        val absPath = file.absolutePath
        if (absPath != null && File(absPath).canRead()) {
            File(absPath).inputStream()
        } else {
            appContext.contentResolver.openInputStream(file.uriString.toUri())
        }
    } catch (_: Exception) {
        null
    }

    private fun bitmapToInputBuffer(
        bitmap: Bitmap,
        width: Int,
        height: Int,
        dataType: DataType
    ): ByteBuffer {
        val bytesPerChannel = if (dataType == DataType.FLOAT32) 4 else 1
        val buffer = ByteBuffer.allocateDirect(width * height * 3 * bytesPerChannel)
        buffer.order(ByteOrder.nativeOrder())

        val pixels = IntArray(width * height)
        bitmap.getPixels(pixels, 0, width, 0, 0, width, height)

        if (dataType == DataType.UINT8) {
            for (pixel in pixels) {
                buffer.put(((pixel shr 16) and 0xFF).toByte())
                buffer.put(((pixel shr 8) and 0xFF).toByte())
                buffer.put((pixel and 0xFF).toByte())
            }
        } else {
            for (pixel in pixels) {
                buffer.putFloat((((pixel shr 16) and 0xFF) - 127.5f) / 127.5f)
                buffer.putFloat((((pixel shr 8) and 0xFF) - 127.5f) / 127.5f)
                buffer.putFloat(((pixel and 0xFF) - 127.5f) / 127.5f)
            }
        }
        buffer.rewind()
        return buffer
    }

    override fun close() {
        synchronized(lock) {
            try {
                interpreter?.close()
            } catch (_: Exception) {
            }
            interpreter = null
            modelAvailable = false
            initialized = false
        }
    }

    companion object {
        const val MODEL_ASSET_NAME = "mobilenet_v1_1.0_224_quant.tflite"
        const val LABELS_ASSET_NAME = "labels_mobilenet_quant_v1_224.txt"
        const val DEFAULT_INPUT_SIZE = 224
        const val MIN_CONFIDENCE_PERCENT = 20

        fun decodeQuantizedTopPrediction(
            rawBytes: ByteArray,
            labels: List<String>
        ): PhotoAiClassification? {
            if (rawBytes.isEmpty()) return null
            var bestIndex = -1
            var bestScore = -1
            for (i in rawBytes.indices) {
                val labelCandidate = labels.getOrNull(i)?.trim().orEmpty()
                if (i == 0 && labelCandidate.equals("background", ignoreCase = true)) continue
                val score = rawBytes[i].toInt() and 0xFF
                if (score > bestScore) {
                    bestScore = score
                    bestIndex = i
                }
            }
            if (bestIndex < 0 || bestScore <= 0) return null
            val confidence = ((bestScore / 255.0) * 100.0).toInt().coerceIn(1, 99)
            if (confidence < MIN_CONFIDENCE_PERCENT) return null
            val rawLabel = formatLabel(labels.getOrNull(bestIndex) ?: "Class #$bestIndex")
            return PhotoAiClassification(
                rawLabel = rawLabel,
                smartCategory = mapLabelToSmartCategory(rawLabel),
                confidencePercent = confidence,
                usedTFLiteModel = true
            )
        }

        fun decodeFloatTopPrediction(
            rawFloats: FloatArray,
            labels: List<String>
        ): PhotoAiClassification? {
            if (rawFloats.isEmpty()) return null
            var bestIndex = -1
            var bestScore = Float.NEGATIVE_INFINITY
            for (i in rawFloats.indices) {
                val labelCandidate = labels.getOrNull(i)?.trim().orEmpty()
                if (i == 0 && labelCandidate.equals("background", ignoreCase = true)) continue
                val score = rawFloats[i]
                if (score.isFinite() && score > bestScore) {
                    bestScore = score
                    bestIndex = i
                }
            }
            if (bestIndex < 0 || bestScore <= 0f) return null
            val normalized = if (bestScore > 1f) bestScore / 100f else bestScore
            val confidence = (normalized * 100f).toInt().coerceIn(1, 99)
            if (confidence < MIN_CONFIDENCE_PERCENT) return null
            val rawLabel = formatLabel(labels.getOrNull(bestIndex) ?: "Class #$bestIndex")
            return PhotoAiClassification(
                rawLabel = rawLabel,
                smartCategory = mapLabelToSmartCategory(rawLabel),
                confidencePercent = confidence,
                usedTFLiteModel = true
            )
        }

        fun formatLabel(raw: String): String {
            val primary = raw.substringBefore(',').trim()
            if (primary.isBlank()) return "Photo"
            return primary.split(' ', '_', '-')
                .filter { it.isNotBlank() }
                .joinToString(" ") { word ->
                    word.replaceFirstChar { ch ->
                        if (ch.isLowerCase()) ch.titlecase(Locale.US) else ch.toString()
                    }
                }
        }

        fun mapLabelToSmartCategory(label: String): String {
            val lower = label.lowercase(Locale.US)
            return when {
                lower.containsAny(
                    "web site", "website", "menu", "envelope", "book", "notebook", "binder",
                    "paper", "receipt", "comic", "letter", "crossword", "newspaper", "packet",
                    "carton", "scoreboard", "sign", "scoreboard", "rule", "ticket"
                ) -> "Document / Text"

                lower.containsAny(
                    "screen", "monitor", "laptop", "desktop", "keyboard", "cellular", "phone",
                    "ipod", "tablet", "television", "oscilloscope", "remote", "digital clock",
                    "digital watch", "modem", "printer", "camera", "joystick"
                ) -> "Screen / Device"

                lower.containsAny(
                    "pizza", "burger", "cheeseburger", "hotdog", "sandwich", "coffee", "espresso",
                    "cup", "mug", "plate", "dish", "cake", "ice cream", "chocolate", "soup", "salad",
                    "banana", "orange", "apple", "strawberry", "pineapple", "broccoli", "mushroom",
                    "pretzel", "bagel", "burrito", "carbonara", "trifle", "wine", "beer", "bakery",
                    "grocery", "dining", "wok", "frying pan", "teapot"
                ) -> "Food & Drink"

                lower.containsAny(
                    "dog", "cat", "retriever", "terrier", "poodle", "shepherd", "husky", "beagle",
                    "pug", "tabby", "persian", "siamese", "bird", "parrot", "owl", "eagle", "duck",
                    "horse", "elephant", "lion", "tiger", "bear", "monkey", "rabbit", "hamster",
                    "fish", "turtle", "butterfly", "bee", "spider", "puppy", "kitten", "wolf", "fox"
                ) -> "Pet / Animal"

                lower.containsAny(
                    "car", "cab", "taxi", "minivan", "jeep", "limousine", "convertible", "sports car",
                    "racer", "truck", "trailer", "pickup", "bus", "trolleybus", "scooter", "moped",
                    "motorcycle", "bicycle", "bike", "train", "locomotive", "airliner", "airplane",
                    "warplane", "helicopter", "boat", "ship", "liner", "speedboat", "canoe", "yacht"
                ) -> "Vehicle"

                lower.containsAny(
                    "mountain", "alp", "valley", "volcano", "cliff", "seashore", "coast", "beach",
                    "lakeside", "lakeshore", "promontory", "sandbar", "coral", "geyser", "waterfall",
                    "forest", "park", "garden", "flower", "daisy", "rose", "sunflower", "tree",
                    "palace", "castle", "church", "mosque", "monastery", "bridge", "viaduct", "fountain",
                    "lighthouse", "pier", "beacon", "dome", "tower", "arch"
                ) -> "Nature / Travel"

                lower.containsAny(
                    "suit", "gown", "dress", "jersey", "t-shirt", "sweatshirt", "cardigan", "coat",
                    "jacket", "jean", "bikini", "maillot", "kimono", "sarong", "sunglass", "hat",
                    "sombrero", "helmet", "wig", "bowtie", "necktie", "shoe", "sneaker", "boot",
                    "sandal", "groom", "bride", "person", "scuba", "ballplayer", "academic"
                ) -> "Portrait / Apparel"

                else -> "Object / Scene"
            }
        }

        fun fallbackHeuristic(file: ScannedFile): PhotoAiClassification {
            val lower = "${file.folderLabel}/${file.name}".lowercase(Locale.US)
            return when {
                file.isScreenshot || lower.contains("screenshot") -> PhotoAiClassification(
                    rawLabel = "Screen Capture",
                    smartCategory = "Screen / Device",
                    confidencePercent = 78,
                    usedTFLiteModel = false
                )
                lower.containsAny("doc", "scan", "receipt", "bill", "invoice", "id") -> PhotoAiClassification(
                    rawLabel = "Paper Document",
                    smartCategory = "Document / Text",
                    confidencePercent = 72,
                    usedTFLiteModel = false
                )
                file.isBlurryCandidate -> PhotoAiClassification(
                    rawLabel = "Low Sharpness Photo",
                    smartCategory = "Review Photo",
                    confidencePercent = 70,
                    usedTFLiteModel = false
                )
                else -> PhotoAiClassification(
                    rawLabel = "Camera Photo",
                    smartCategory = "Object / Scene",
                    confidencePercent = 64,
                    usedTFLiteModel = false
                )
            }
        }

        private fun String.containsAny(vararg keywords: String): Boolean {
            return keywords.any { this.contains(it) }
        }
    }
}
