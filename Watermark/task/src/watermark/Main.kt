package watermark

import java.awt.Color
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.IIOException
import javax.imageio.ImageIO

fun processFile(fileName: String, imageFileBoolean: Boolean = true): BufferedImage? {
    var image: BufferedImage?
    try {
        val imageFile = File(fileName)
        image = ImageIO.read(imageFile)

        if (image == null) {
            println("The file $fileName is not a valid image format.")
            return null
        }
    } catch (_: IIOException) {
        println("The file $fileName doesn't exist.")
        return null
    }

    if (image.colorModel.numColorComponents != 3) {
        if (imageFileBoolean) {
            println("The number of image color components isn't 3.")
        } else {
            println("The number of watermark color components isn't 3.")
        }
        return null
    }

    if (image.colorModel.pixelSize != 24 && image.colorModel.pixelSize != 32) {
        if (imageFileBoolean) {
            println("The image isn't 24 or 32-bit.")
        } else {
            println("The watermark isn't 24 or 32-bit.")
        }
        return null
    }

    return image
}

fun applyWatermark(image: BufferedImage,
                   watermark: BufferedImage,
                   weight: Int, useAlpha: Boolean,
                   transparentColor: Color?,
                   positionSingle: Boolean = false,
                   positionGrid: Boolean = true,
                   watermarkX: Int = -1,
                   watermarkY: Int = -1): BufferedImage {
    val output = BufferedImage(image.width, image.height, BufferedImage.TYPE_INT_RGB)
    for (y in 0 until image.height) {
        for (x in 0 until image.width) {
            val original = Color(image.getRGB(x, y))
            val watermarkXPosition = if (positionSingle) {
                x - watermarkX
            } else if (positionGrid) {
                x % watermark.width
            } else {
                -1
            }
            val watermarkYPosition = if (positionSingle) {
                y - watermarkY
            } else if (positionGrid) {
                y % watermark.height
            } else {
                -1
            }

            val isWatermarkPixel = watermarkXPosition in 0 until watermark.width &&
                    watermarkYPosition in 0 until watermark.height

            if (!isWatermarkPixel) {
                output.setRGB(x, y, original.rgb)
                continue
            }

            val watermarkPixel = Color(
                watermark.getRGB(watermarkXPosition, watermarkYPosition),
                true
            )
            val isTransparent = if (useAlpha) {
                watermarkPixel.alpha == 0
            } else {
                transparentColor != null &&
                        watermarkPixel.red == transparentColor.red &&
                        watermarkPixel.green == transparentColor.green &&
                        watermarkPixel.blue == transparentColor.blue
            }

            val result = if (isTransparent) {
                original
            } else {
                Color(
                    (weight * watermarkPixel.red + (100 - weight) * original.red) / 100,
                    (weight * watermarkPixel.green + (100 - weight) * original.green) / 100,
                    (weight * watermarkPixel.blue + (100 - weight) * original.blue) / 100
                )
            }
            output.setRGB(x, y, result.rgb)
        }
    }

    return output
}

fun main() {
    println("Input the image filename:")
    val imageFilename = readln()
    val image = processFile(imageFilename, true) ?: return

    println("Input the watermark image filename:")
    val watermarkFilename = readln()
    val watermark = processFile(watermarkFilename, false) ?: return

    if (watermark.height > image.height || watermark.width > image.width) {
        println("The watermark's dimensions are larger.")
        return
    }

    var useAlpha = false
    var useTransparencyColor: Boolean
    var transparentRed: Int? = null
    var transparentGreen: Int? = null
    var transparentBlue: Int? = null
    var transparentColor: Color? = null

    if (watermark.transparency == BufferedImage.TRANSLUCENT) {
        println("Do you want to use the watermark's Alpha channel?")
        useAlpha = readln().lowercase() == "yes"
    } else {
        println("Do you want to set a transparency color?")
        useTransparencyColor = readln().lowercase() == "yes"

        if (useTransparencyColor) {
            println("Input a transparency color ([Red] [Green] [Blue]):")
            val rgb = readln().split(" ")

            if (rgb.size == 3) {
                transparentRed = rgb[0].toIntOrNull()
                transparentGreen = rgb[1].toIntOrNull()
                transparentBlue = rgb[2].toIntOrNull()
            }

            if ((transparentRed == null ||
                transparentGreen == null ||
                transparentBlue == null) ||
                (transparentRed !in 0..255 ||
                        transparentGreen !in 0..255 ||
                        transparentBlue !in 0..255)) {
                println("The transparency color input is invalid.")
                return
            } else {
                transparentColor = Color(transparentRed, transparentGreen, transparentBlue)
            }
        }
    }

    println("Input the watermark transparency percentage (Integer 0-100):")
    val weight = readln().toIntOrNull()

    if (weight == null) {
        println("The transparency percentage isn't an integer number.")
        return
    } else {
        if (weight !in 0..100) {
            println("The transparency percentage is out of range.")
            return
        }
    }

    println("Choose the position method (single, grid):")
    val positionMethod = readln()
    var watermarkPositionX = -1
    var watermarkPositionY = -1
    var positionSingle = false
    var positionGrid = false

    when (positionMethod.lowercase()) {
        "single" -> {
            val diffX = image.width - watermark.width
            val diffY = image.height - watermark.height
            println("Input the watermark position ([x 0-$diffX] [y 0-$diffY]):")
            val watermarkPosition = readln().split(" ")

            if (watermarkPosition.size != 2 ||
                watermarkPosition[0].toIntOrNull() == null ||
                watermarkPosition[1].toIntOrNull() == null
            ) {
                println("The position input is invalid.")
                return
            } else {
                watermarkPositionX = watermarkPosition[0].toInt()
                watermarkPositionY = watermarkPosition[1].toInt()

                if (watermarkPositionX !in 0..diffX || watermarkPositionY !in 0..diffY) {
                    println("The position input is out of range.")
                    return
                }
            }
            positionSingle = true
        }
        "grid" -> {
            positionGrid = true
        }
        else -> {
            println("The position method input is invalid.")
            return
        }
    }

    println("Input the output image filename (jpg or png extension):")
    val (outputFilename, outputExtension) = readln().split(".")

    if (outputExtension != "jpg" && outputExtension != "png") {
        println("The output file extension isn't \"jpg\" or \"png\".")
        return
    }

    val output = applyWatermark(image,
        watermark,
        weight,
        useAlpha,
        transparentColor,
        positionSingle,
        positionGrid,
        watermarkPositionX,
        watermarkPositionY)

    ImageIO.write(output, outputExtension, File("$outputFilename.$outputExtension"))

    println("The watermarked image $outputFilename.$outputExtension has been created.")
}