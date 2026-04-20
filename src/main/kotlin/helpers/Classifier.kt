package com.example.helpers

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import java.awt.image.BufferedImage
import java.io.ByteArrayInputStream
import java.nio.FloatBuffer
import javax.imageio.ImageIO

class OnnxClassifier(modelPath: String) {

    private val env: OrtEnvironment = OrtEnvironment.getEnvironment()
    private val session: OrtSession

    init {
        println("Loading model from $modelPath")
        val modelBytes = this::class.java.classLoader.getResourceAsStream(modelPath)?.readBytes()
            ?: throw IllegalArgumentException("Model file not found at $modelPath")
        session = env.createSession(modelBytes)
        println("Loaded model from $modelPath")
    }

    fun predict(imageBytes: ByteArray): FloatArray {
        val originalImage = ImageIO.read(ByteArrayInputStream(imageBytes))
            ?: throw IllegalArgumentException("Invalid image format")

        // 1. Resize Image to 224x224 (Expected by MobileNetV2)
        val resizedImage = BufferedImage(224, 224, BufferedImage.TYPE_INT_RGB)
        val g = resizedImage.createGraphics()
        g.drawImage(originalImage, 0, 0, 224, 224, null)
        g.dispose()

        // 2. Convert Image to NCHW Tensor (Batch=1, Channels=3, Height=224, Width=224)
        val tensor = createTensor(resizedImage)

        // 3. Run Inference
        tensor.use { inputTensor ->
            // Use the input name defined in your ONNX model.
            // Often it's "input", "input:0", or something similar.
            val inputName = session.inputNames.iterator().next()
            val results = session.run(mapOf(inputName to inputTensor))

            results.use { output ->
                // Extract the float array from the first output node
                val outputValues = output[0].value as Array<FloatArray>
                return outputValues[0] // Return the predictions for the single batch item
            }
        }
    }

    private fun createTensor(image: BufferedImage): OnnxTensor {
        val width = image.width
        val height = image.height
        val channels = 3

        val floatBuffer = FloatBuffer.allocate(1 * height * width * channels)

        // Extract RGB values and convert to NHWC format (Height, Width, Channels)
        for (y in 0 until height) {
            for (x in 0 until width) {
                val rgb = image.getRGB(x, y)

                // Extract and normalize pixel values to [0, 1]
                val r = ((rgb shr 16) and 0xFF) / 255.0f
                val g = ((rgb shr 8) and 0xFF) / 255.0f
                val b = (rgb and 0xFF) / 255.0f

                // Put them sequentially: R, G, B
                floatBuffer.put(r)
                floatBuffer.put(g)
                floatBuffer.put(b)
            }
        }
        floatBuffer.rewind()

        // NEW SHAPE: [Batch Size, Height, Width, Channels]
        val shape = longArrayOf(1, height.toLong(), width.toLong(), channels.toLong())

        return OnnxTensor.createTensor(env, floatBuffer, shape)
    }
}