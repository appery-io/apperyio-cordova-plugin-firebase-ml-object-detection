//
//  APRMLImageEncode.h
//  ML_Kit_Demo_Dev
//
//  Created by Yurii Samoienko on 28.07.2022.
//

#import <Foundation/Foundation.h>

NS_ASSUME_NONNULL_BEGIN

@interface APRMLODImageEncoder : NSObject

+ (NSString * _Nullable)encodeToStringPhoto:(UIImage * _Nullable)photoImage encodingType:(NSUInteger)encodingType cameraResultTypeBase64:(NSUInteger)frameImageResultType;

@end

NS_ASSUME_NONNULL_END
