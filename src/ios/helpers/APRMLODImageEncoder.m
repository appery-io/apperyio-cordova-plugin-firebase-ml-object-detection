//
//  APRMLImageEncode.m
//  ML_Kit_Demo_Dev
//
//  Created by Yurii Samoienko on 28.07.2022.
//

#import "APRMLODImageEncoder.h"
#import "APRMLODDetectorOptions.h"

@implementation APRMLODImageEncoder

+ (NSString * _Nullable)encodeToStringPhoto:(UIImage * _Nullable)photoImage encodingType:(NSUInteger)encodingType cameraResultTypeBase64:(NSUInteger)frameImageResultType {
    NSString *photoBase64 = nil;
    if (photoImage != nil) {
        if (frameImageResultType == CameraResultTypeBase64) {
            if (encodingType == EncodingTypeJPEG) {
                photoBase64 = [self encodeToJpegBase64StringWithImage: photoImage];
            }
            else if (encodingType == EncodingTypePNG) {
                photoBase64 = [self encodeToPngBase64StringWithImage:photoImage];
            }
        } else if (frameImageResultType == CameraResultTypeDataUrl) {
            if (encodingType == EncodingTypeJPEG) {
                photoBase64 = [self encodeToJpegDataUrlStringWithImage: photoImage];
            }
            else if (encodingType == EncodingTypePNG) {
                photoBase64 = [self encodeToPngDataUrlStringWithImage: photoImage];
            }
        }
    }
    return photoBase64;
}

+ (NSString *)encodeToJpegDataUrlStringWithImage:(UIImage*)image  {
    NSString *base64 = [self encodeToJpegBase64StringWithImage: image];
    NSString *result = [NSString stringWithFormat:@"data:image/jpeg;base64,%@", base64];
    return result;
}

+ (NSString *)encodeToJpegBase64StringWithImage: (UIImage*)image {
    NSString *result = [UIImageJPEGRepresentation(image, 1.0) base64EncodedStringWithOptions:NSDataBase64Encoding64CharacterLineLength];
    return result;
}

+ (NSString *)encodeToPngBase64StringWithImage: (UIImage*)image {
    NSString *result = [UIImagePNGRepresentation([self getImageWithFixedOrientationFromImage:image]) base64EncodedStringWithOptions:NSDataBase64Encoding64CharacterLineLength];
    return result;
}

+ (NSString *)encodeToPngDataUrlStringWithImage: (UIImage*)image {
    NSString *base64 = [self encodeToPngBase64StringWithImage:image];
    NSString *result = [NSString stringWithFormat:@"data:image/png;base64,%@", base64];
    return result;
}

+ (UIImage *)getImageWithFixedOrientationFromImage: (UIImage*)image {

    // No-op if the orientation is already correct
    if (image.imageOrientation == UIImageOrientationUp) return image;

    // We need to calculate the proper transformation to make the image upright.
    // We do it in 2 steps: Rotate if Left/Right/Down, and then flip if Mirrored.
    CGAffineTransform transform = CGAffineTransformIdentity;

    switch (image.imageOrientation) {
        case UIImageOrientationDown:
        case UIImageOrientationDownMirrored:
            transform = CGAffineTransformTranslate(transform, image.size.width, image.size.height);
            transform = CGAffineTransformRotate(transform, M_PI);
            break;

        case UIImageOrientationLeft:
        case UIImageOrientationLeftMirrored:
            transform = CGAffineTransformTranslate(transform, image.size.width, 0);
            transform = CGAffineTransformRotate(transform, M_PI_2);
            break;

        case UIImageOrientationRight:
        case UIImageOrientationRightMirrored:
            transform = CGAffineTransformTranslate(transform, 0, image.size.height);
            transform = CGAffineTransformRotate(transform, -M_PI_2);
            break;
        case UIImageOrientationUp:
        case UIImageOrientationUpMirrored:
            break;
    }

    switch (image.imageOrientation) {
        case UIImageOrientationUpMirrored:
        case UIImageOrientationDownMirrored:
            transform = CGAffineTransformTranslate(transform, image.size.width, 0);
            transform = CGAffineTransformScale(transform, -1, 1);
            break;

        case UIImageOrientationLeftMirrored:
        case UIImageOrientationRightMirrored:
            transform = CGAffineTransformTranslate(transform, image.size.height, 0);
            transform = CGAffineTransformScale(transform, -1, 1);
            break;
        case UIImageOrientationUp:
        case UIImageOrientationDown:
        case UIImageOrientationLeft:
        case UIImageOrientationRight:
            break;
    }

    // Now we draw the underlying CGImage into a new context, applying the transform
    // calculated above.
    CGContextRef ctx = CGBitmapContextCreate(NULL, image.size.width, image.size.height,
                                             CGImageGetBitsPerComponent(image.CGImage), 0,
                                             CGImageGetColorSpace(image.CGImage),
                                             CGImageGetBitmapInfo(image.CGImage));
    CGContextConcatCTM(ctx, transform);
    switch (image.imageOrientation) {
        case UIImageOrientationLeft:
        case UIImageOrientationLeftMirrored:
        case UIImageOrientationRight:
        case UIImageOrientationRightMirrored:
            // Grr...
            CGContextDrawImage(ctx, CGRectMake(0,0,image.size.height,image.size.width), image.CGImage);
            break;

        default:
            CGContextDrawImage(ctx, CGRectMake(0,0,image.size.width,image.size.height), image.CGImage);
            break;
    }

    // And now we just create a new UIImage from the drawing context
    CGImageRef cgimg = CGBitmapContextCreateImage(ctx);
    UIImage *img = [UIImage imageWithCGImage:cgimg];
    CGContextRelease(ctx);
    CGImageRelease(cgimg);
    return img;
}

@end
