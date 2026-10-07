// Rebuild the geometric brand icon: swift native/scripts/make-app-icon.swift
import Foundation
import CoreGraphics
import ImageIO
import UniformTypeIdentifiers

let context = CGContext(data: nil, width: 1024, height: 1024, bitsPerComponent: 8,
                        bytesPerRow: 0, space: CGColorSpaceCreateDeviceRGB(),
                        bitmapInfo: CGImageAlphaInfo.noneSkipLast.rawValue)!
context.setFillColor(CGColor(red: 5 / 255, green: 5 / 255, blue: 5 / 255, alpha: 1))
context.fill(CGRect(x: 0, y: 0, width: 1024, height: 1024))
context.translateBy(x: 280, y: 812)
context.scaleBy(x: 6, y: -6)
context.setFillColor(CGColor(red: 232 / 255, green: 1, blue: 107 / 255, alpha: 1))
context.fill(CGRect(x: 0, y: 0, width: 23, height: 100))
for (y, width) in [(CGFloat(0), CGFloat(55)), (CGFloat(40), CGFloat(43))] {
    context.move(to: CGPoint(x: 23, y: y))
    context.addLine(to: CGPoint(x: 23 + width, y: y))
    context.addLine(to: CGPoint(x: 3 + width, y: y + 20))
    context.addLine(to: CGPoint(x: 23, y: y + 20))
    context.closePath()
    context.fillPath()
}
let url = URL(fileURLWithPath: "native/FourSets/Assets.xcassets/AppIcon.appiconset/AppIcon.png")
let destination = CGImageDestinationCreateWithURL(url as CFURL, UTType.png.identifier as CFString, 1, nil)!
CGImageDestinationAddImage(destination, context.makeImage()!, nil)
precondition(CGImageDestinationFinalize(destination))
