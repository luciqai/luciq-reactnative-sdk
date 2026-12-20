//
//  LuciqBugReportingTests.m
//  LuciqSampleTests
//
//  Created by Salma Ali on 7/30/19.
//  Copyright © 2019 Facebook. All rights reserved.
//

#import <XCTest/XCTest.h>
#import "OCMock/OCMock.h"
#import "LuciqBugReportingBridge.h"
#import "LCQCustomReport+RN.h"
#import <LuciqSDK/LCQTypes.h>
#import "LuciqSDK/LuciqSDK.h"
#import "LCQConstants.h"

@interface LuciqBugReportingTests : XCTestCase
@property (nonatomic, retain) LuciqBugReportingBridge *luciqBridge;
@end

@implementation LuciqBugReportingTests

- (void)setUp {
  // Put setup code here. This method is called before the invocation of each test method in the class.
  self.luciqBridge = [[LuciqBugReportingBridge alloc] init];
}

/*
 +------------------------------------------------------------------------+
 |                          Bug Reporting Module                          |
 +------------------------------------------------------------------------+
 */

- (void) testgivenBoolean$setBugReportingEnabled_whenQuery_thenShouldCallNativeApi {
  id mock = OCMClassMock([LCQBugReporting class]);
  BOOL enabled = YES;
  [self.luciqBridge setEnabled:enabled];
  OCMVerify([mock setEnabled:enabled]);
}

- (void) testgivenInvocationEvent$setInvocationEvents_whenQuery_thenShouldCallNativeApiWithArgs {
  NSArray *invocationEventsArr;
  invocationEventsArr = [NSArray arrayWithObjects:  @(LCQInvocationEventScreenshot), nil];

  [self.luciqBridge setInvocationEvents:invocationEventsArr];
  LCQInvocationEvent invocationEvents = 0;
  for (NSNumber *boxedValue in invocationEventsArr) {
    invocationEvents |= [boxedValue intValue];
  }
  XCTAssertEqual(LCQBugReporting.invocationEvents, invocationEvents);
}

- (void) testgivenHandler$setOnInvokeHandler_whenQuery_thenShouldCallNativeApi {
  id partialMock = OCMPartialMock(self.luciqBridge);
  [partialMock setOnInvokeHandler];
  XCTAssertNotNil(LCQBugReporting.willInvokeHandler);
  OCMStub([partialMock sendEventWithName:@"LCQpreInvocationHandler" body:nil]);
  LCQBugReporting.willInvokeHandler();
  OCMVerify([partialMock sendEventWithName:@"LCQpreInvocationHandler" body:nil]);
}


- (void) testgivenHandlerCANCEL$setOnSDKDismissedHandler_whenQuery_thenShouldCallNativeApi {
  id partialMock = OCMPartialMock(self.luciqBridge);
  [partialMock setOnSDKDismissedHandler];
  XCTAssertNotNil(LCQBugReporting.didDismissHandler);
  NSDictionary *result = @{ @"dismissType": @"CANCEL",
                            @"reportType": @"bug"};
  OCMStub([partialMock sendEventWithName:@"LCQpostInvocationHandler" body:result]);
  LCQBugReporting.didDismissHandler(LCQDismissTypeCancel,LCQReportCategoryBug);
  OCMVerify([partialMock sendEventWithName:@"LCQpostInvocationHandler" body:result]);
}

- (void) testgivenHandlerSUBMIT$setOnSDKDismissedHandler_whenQuery_thenShouldCallNativeApi {
  id partialMock = OCMPartialMock(self.luciqBridge);
  [partialMock setOnSDKDismissedHandler];
  XCTAssertNotNil(LCQBugReporting.didDismissHandler);

  NSDictionary *result = @{ @"dismissType": @"SUBMIT",
                            @"reportType": @"feedback"};
  OCMStub([partialMock sendEventWithName:@"LCQpostInvocationHandler" body:result]);
  LCQBugReporting.didDismissHandler(LCQDismissTypeSubmit,LCQReportCategoryFeedback);
  OCMVerify([partialMock sendEventWithName:@"LCQpostInvocationHandler" body:result]);
}

- (void) testgivenHandlerADD_ATTACHMENT$setOnSDKDismissedHandler_whenQuery_thenShouldCallNativeApi {
  id partialMock = OCMPartialMock(self.luciqBridge);
  [partialMock setOnSDKDismissedHandler];
  XCTAssertNotNil(LCQBugReporting.didDismissHandler);
  NSDictionary *result = @{ @"dismissType": @"ADD_ATTACHMENT",
                            @"reportType": @"feedback"};
  OCMStub([partialMock sendEventWithName:@"LCQpostInvocationHandler" body:result]);
  LCQBugReporting.didDismissHandler(LCQDismissTypeAddAttachment,LCQReportCategoryFeedback);
  OCMVerify([partialMock sendEventWithName:@"LCQpostInvocationHandler" body:result]);
}

- (void) skip_testgivenDouble$setShakingThresholdForiPhone_whenQuery_thenShouldCallNativeApi {
  double threshold = 12;
  [self.luciqBridge setShakingThresholdForiPhone:threshold];
  XCTAssertEqual(LCQBugReporting.shakingThresholdForiPhone, threshold);
}

- (void) skip_testgivenDouble$setShakingThresholdForiPad_whenQuery_thenShouldCallNativeApi {
  double threshold = 12;
  [self.luciqBridge setShakingThresholdForiPad:threshold];
  XCTAssertEqual(LCQBugReporting.shakingThresholdForiPad, threshold);
}

- (void) testgivenExtendedBugReportMode$setExtendedBugReportMode_whenQuery_thenShouldCallNativeApi {
  LCQExtendedBugReportMode extendedBugReportMode = LCQExtendedBugReportModeEnabledWithOptionalFields;
  [self.luciqBridge setExtendedBugReportMode:extendedBugReportMode];
  XCTAssertEqual(LCQBugReporting.extendedBugReportMode, extendedBugReportMode);
}

- (void) testgivenArray$setReportTypes_whenQuery_thenShouldCallNativeApi {
  id mock = OCMClassMock([LCQBugReporting class]);
  NSArray *reportTypesArr = [NSArray arrayWithObjects:  @(LCQReportCategoryBug), nil];
  LCQBugReportingReportType reportTypes = 0;
  for (NSNumber *boxedValue in reportTypesArr) {
    reportTypes |= [boxedValue intValue];
  }
  OCMStub([mock setPromptOptionsEnabledReportTypes:reportTypes]);
  [self.luciqBridge setReportTypes:reportTypesArr];
  OCMVerify([mock setPromptOptionsEnabledReportTypes:reportTypes]);
}


- (void) testgivenArgs$showBugReportingWithReportTypeAndOptions_whenQuery_thenShouldCallNativeApi {
  id mock = OCMClassMock([LCQBugReporting class]);
  LCQBugReportingReportType reportType = LCQBugReportingReportTypeBug;
  NSArray *options = [NSArray arrayWithObjects:  @(LCQBugReportingOptionEmailFieldOptional), nil];
  LCQBugReportingOption parsedOptions = 0;
  for (NSNumber *boxedValue in options) {
    parsedOptions |= [boxedValue intValue];
  }
  OCMStub([mock showWithReportType:reportType options:parsedOptions]);
  [self.luciqBridge show:reportType options:options];

  XCTestExpectation *expectation = [self expectationWithDescription:@"Test ME PLX"];

  [[NSRunLoop mainRunLoop] performBlock:^{
    OCMVerify([mock showWithReportType:reportType options:parsedOptions]);
    [expectation fulfill];
  }];

  [self waitForExpectationsWithTimeout:EXPECTATION_TIMEOUT handler:nil];
}

- (void) testShowPrompt {
  id mock = OCMClassMock([LCQBugReporting class]);
  OCMStub([mock show]);
  [self.luciqBridge showPrompt];

  XCTestExpectation *expectation = [self expectationWithDescription:@"Prompt is shown"];

  [[NSRunLoop mainRunLoop] performBlock:^{
    OCMVerify([mock show]);
    [expectation fulfill];
  }];

  [self waitForExpectationsWithTimeout:EXPECTATION_TIMEOUT handler:nil];
}

- (void) testgivenBoolean$setAutoScreenRecordingEnabled_whenQuery_thenShouldCallNativeApi {
  BOOL enabled = true;
  [self.luciqBridge setAutoScreenRecordingEnabled:enabled];
  XCTAssertTrue(LCQBugReporting.autoScreenRecordingEnabled);
}

- (void) testgivenArgs$setAutoScreenRecordingDuration_whenQuery_thenShouldCallNativeApi {
  id mock = OCMClassMock([LCQBugReporting class]);
  CGFloat duration = 12.3;
  [self.luciqBridge setAutoScreenRecordingDuration:duration];
  OCMVerify([mock setAutoScreenRecordingDuration:duration]);
}

- (void) testgivenBoolean$setViewHierarchyEnabled_whenQuery_thenShouldCallNativeApi {
  id mock = OCMClassMock([LCQBugReporting class]);
  BOOL enabled = true;
  [self.luciqBridge setViewHierarchyEnabled:enabled];
  OCMVerify([mock setShouldCaptureViewHierarchy:enabled]);
}

- (void) testSetDisclaimerText {
  id mock = OCMClassMock([LCQBugReporting class]);
  NSString *text = @"This is a disclaimer text!";

  OCMStub([mock setDisclaimerText:text]);
  [self.luciqBridge setDisclaimerText:text];
  OCMVerify([mock setDisclaimerText:text]);
}

- (void)testAddUserConsentWithKey {
  id mock = OCMClassMock([LCQBugReporting class]);

  NSString *key = @"testKey";
  NSString *description = @"Consent description";
  BOOL mandatory = YES;
  BOOL checked = NO;
  NSNumber *actionType = @2;
  LCQConsentAction mappedActionType = (LCQConsentAction)[actionType integerValue];

  [self.luciqBridge addUserConsent:key
                                  description:description
                                    mandatory:mandatory
                                      checked:checked
                                   actionType:actionType];

  OCMVerify([mock addUserConsentWithKey:key
                                        description:description
                                          mandatory:mandatory
                                            checked:checked
                                         actionType:mappedActionType]);
}

- (void) testSetProactiveReportingConfigurations {
  id mock = OCMClassMock([LCQBugReporting class]);
  BOOL enabled = true;
  NSNumber* gap = @2;
  NSNumber* delay = @4;

  LCQProactiveReportingConfigurations *configurations = [[LCQProactiveReportingConfigurations alloc] init];
  configurations.enabled = enabled; //Enable/disable
  configurations.gapBetweenModals = gap; // Time in seconds
  configurations.modalDelayAfterDetection = delay; // Time in seconds

  OCMStub([mock setProactiveReportingConfigurations:OCMOCK_ANY]);

  [self.luciqBridge setProactiveReportingConfigurations:enabled gap:gap model:delay];

  // Verify that the method is called with the correct properties (using OCMArg to match properties)
  OCMVerify([mock setProactiveReportingConfigurations:[OCMArg checkWithBlock:^BOOL(id obj) {
      LCQProactiveReportingConfigurations *config = (LCQProactiveReportingConfigurations *)obj;
      return config.enabled == enabled &&
             [config.gapBetweenModals isEqualToNumber:gap] &&
             [config.modalDelayAfterDetection isEqualToNumber:delay];
    }]]);
}

/*
 +------------------------------------------------------------------------+
 |                            Custom reports                              |
 +------------------------------------------------------------------------+
 */

- (void)testgivenIdentifiers$setReportCategoriesScope_whenQuery_thenShouldSetNativeProperty {
  id mock = OCMClassMock([LCQBugReporting class]);
  NSArray *identifiers = @[@"checkout", @"refund"];
  [self.luciqBridge setReportCategoriesScope:identifiers];
  OCMVerify([mock setReportCategoriesScope:identifiers]);
}

- (void)testgivenNil$setReportCategoriesScope_whenQuery_thenShouldClearNativeProperty {
  id mock = OCMClassMock([LCQBugReporting class]);
  [self.luciqBridge setReportCategoriesScope:nil];
  OCMVerify([mock setReportCategoriesScope:nil]);
}

- (void)testgivenFullDictionary$lcq_reportWithType_thenShouldBuildReport {
  NSDictionary *dictionary = @{
    @"comment": @"Refund was for the wrong amount",
    @"email": @"reporter@example.com",
    @"categoryIdentifier": @"checkout-refund",
    @"answers": @{
      @"f_reason": @[@"o_wrong_amount"],
      @"f_items": @[@"o_item_a", @"o_item_b"],
      @"f_details": @[@"Charged twice on the same order"],
    },
    @"consents": @{@"c_share_logs": @YES, @"c_contact_me": @NO},
    @"extendedFields": @{
      @"repro_steps": @"1. Pay 2. Request a refund",
      @"actual_result": @"Refund of 0.00",
      @"expected_result": @"Full refund",
    },
    @"screenshot": @"currentScreen",
  };

  LCQCustomReport *report = [LCQCustomReport lcq_reportWithType:LCQBugReportingReportTypeBug dictionary:dictionary];

  // Answers, consents and extended fields have no public getters.
  XCTAssertEqual(report.reportType, LCQBugReportingReportTypeBug);
  XCTAssertEqualObjects(report.comment, @"Refund was for the wrong amount");
  XCTAssertEqualObjects(report.email, @"reporter@example.com");
  XCTAssertEqualObjects(report.categoryIdentifier, @"checkout-refund");
  XCTAssertNotNil(report.screenshot);
}

- (void)testgivenImageScreenshot$lcq_reportWithType_thenShouldSetScreenshotFromTheImage {
  UIGraphicsImageRenderer *renderer = [[UIGraphicsImageRenderer alloc] initWithSize:CGSizeMake(2, 3)];
  NSString *path = [NSTemporaryDirectory() stringByAppendingPathComponent:@"lcq custom report shot.png"];
  [[renderer PNGDataWithActions:^(UIGraphicsImageRendererContext *context) {}] writeToFile:path atomically:YES];
  id mock = OCMClassMock([LCQReportScreenshot class]);

  // A file:// URI, encoded or not, and a path without a scheme are all read as a file.
  for (NSString *imageUri in @[[NSURL fileURLWithPath:path].absoluteString, [@"file://" stringByAppendingString:path], path]) {
    [LCQCustomReport lcq_reportWithType:LCQBugReportingReportTypeBug dictionary:@{@"screenshot": @{@"imageUri": imageUri}}];
  }

  OCMVerify(times(3), [mock fromImage:[OCMArg checkWithBlock:^BOOL(UIImage *image) {
    return image.CGImage != nil && CGImageGetWidth(image.CGImage) > 0;
  }]]);
}

- (void)testgivenUnreadableImageScreenshot$lcq_reportWithType_thenShouldSetAnEmptyImage {
  id mock = OCMClassMock([LCQReportScreenshot class]);

  [LCQCustomReport lcq_reportWithType:LCQBugReportingReportTypeBug dictionary:@{@"screenshot": @{@"imageUri": @"/no/such/image.png"}}];

  OCMVerify([mock fromImage:[OCMArg checkWithBlock:^BOOL(UIImage *image) {
    return image != nil && image.CGImage == nil;
  }]]);
}

- (void)testgivenEmptyDictionary$lcq_reportWithType_thenShouldBuildReportWithDefaults {
  LCQCustomReport *report = [LCQCustomReport lcq_reportWithType:LCQBugReportingReportTypeFeedback dictionary:@{}];

  XCTAssertEqual(report.reportType, LCQBugReportingReportTypeFeedback);
  XCTAssertNil(report.comment);
  XCTAssertNil(report.email);
  XCTAssertNil(report.categoryIdentifier);
}

// A class mock answers every selector itself, category methods included, so
// `[mock lcq_dictionaryRepresentation]` is nil. This runs the real one with the mock as `self`.
static NSDictionary *LCQRealDictionaryRepresentation(Class cls, id mock) {
  SEL selector = @selector(lcq_dictionaryRepresentation);
  NSDictionary *(*implementation)(id, SEL) = (NSDictionary *(*)(id, SEL))[cls instanceMethodForSelector:selector];
  return implementation(mock, selector);
}

- (LCQCustomReportFieldError *)fieldErrorWithField:(LCQCustomReportField)field key:(NSString *)key problem:(LCQCustomReportProblem)problem {
  LCQCustomReportFieldError *error = OCMClassMock([LCQCustomReportFieldError class]);
  OCMStub([error field]).andReturn(field);
  OCMStub([error key]).andReturn(key);
  OCMStub([error problem]).andReturn(problem);
  return error;
}

- (LCQCustomReportResult *)resultWithStatus:(LCQCustomReportStatus)status reason:(LCQCustomReportNotSentReason)reason errors:(NSArray *)errors {
  LCQCustomReportResult *result = OCMClassMock([LCQCustomReportResult class]);
  OCMStub([result status]).andReturn(status);
  OCMStub([result notSentReason]).andReturn(reason);
  OCMStub([result errors]).andReturn(errors);
  OCMStub([result lcq_dictionaryRepresentation]).andReturn(LCQRealDictionaryRepresentation([LCQCustomReportResult class], result));
  return result;
}

- (void)testgivenQueuedResult$lcq_dictionaryRepresentation_thenShouldMatchFixture {
  LCQCustomReportResult *result = [self resultWithStatus:LCQCustomReportStatusQueued reason:LCQCustomReportNotSentReasonNotApplicable errors:@[]];
  NSDictionary *expected = @{@"status": @"queued", @"errors": @[]};
  XCTAssertEqualObjects([result lcq_dictionaryRepresentation], expected);
}

- (void)testgivenNotSentResult$lcq_dictionaryRepresentation_thenShouldMatchFixture {
  LCQCustomReportResult *result = [self resultWithStatus:LCQCustomReportStatusNotSent reason:LCQCustomReportNotSentReasonTryLater errors:@[]];
  NSDictionary *expected = @{@"status": @"notSent", @"notSentReason": @"tryLater", @"errors": @[]};
  XCTAssertEqualObjects([result lcq_dictionaryRepresentation], expected);
}

- (void)testgivenInvalidResult$lcq_dictionaryRepresentation_thenShouldMatchFixture {
  NSArray *errors = @[
    [self fieldErrorWithField:LCQCustomReportFieldCategory key:nil problem:LCQCustomReportProblemMissing],
    [self fieldErrorWithField:LCQCustomReportFieldAnswer key:@"f_reason" problem:LCQCustomReportProblemUnknown],
    [self fieldErrorWithField:LCQCustomReportFieldComment key:nil problem:LCQCustomReportProblemTooShort],
    [self fieldErrorWithField:LCQCustomReportFieldEmail key:nil problem:LCQCustomReportProblemInvalid],
    [self fieldErrorWithField:LCQCustomReportFieldConsent key:@"c_share_logs" problem:LCQCustomReportProblemMissing],
    [self fieldErrorWithField:LCQCustomReportFieldExtendedField key:@"repro_steps" problem:LCQCustomReportProblemMissing],
    [self fieldErrorWithField:LCQCustomReportFieldScreenshot key:nil problem:LCQCustomReportProblemInvalid],
  ];
  LCQCustomReportResult *result = [self resultWithStatus:LCQCustomReportStatusInvalid reason:LCQCustomReportNotSentReasonNotApplicable errors:errors];
  NSDictionary *expected = @{
    @"status": @"invalid",
    @"errors": @[
      @{@"field": @"category", @"key": [NSNull null], @"problem": @"missing"},
      @{@"field": @"answer", @"key": @"f_reason", @"problem": @"unknown"},
      @{@"field": @"comment", @"key": [NSNull null], @"problem": @"tooShort"},
      @{@"field": @"email", @"key": [NSNull null], @"problem": @"invalid"},
      @{@"field": @"consent", @"key": @"c_share_logs", @"problem": @"missing"},
      @{@"field": @"extendedField", @"key": @"repro_steps", @"problem": @"missing"},
      @{@"field": @"screenshot", @"key": [NSNull null], @"problem": @"invalid"},
    ],
  };
  XCTAssertEqualObjects([result lcq_dictionaryRepresentation], expected);
}

- (LCQReportConfigurationFieldOption *)optionWithKey:(NSString *)key label:(NSString *)label {
  LCQReportConfigurationFieldOption *option = OCMClassMock([LCQReportConfigurationFieldOption class]);
  OCMStub([option key]).andReturn(key);
  OCMStub([option label]).andReturn(label);
  return option;
}

- (LCQReportConfigurationField *)fieldWithKey:(NSString *)key type:(LCQReportConfigurationFieldType)type label:(NSString *)label placeholder:(NSString *)placeholder required:(BOOL)required options:(NSArray *)options {
  LCQReportConfigurationField *field = OCMClassMock([LCQReportConfigurationField class]);
  OCMStub([field key]).andReturn(key);
  OCMStub([field type]).andReturn(type);
  OCMStub([field label]).andReturn(label);
  OCMStub([field placeholder]).andReturn(placeholder);
  OCMStub([field isRequired]).andReturn(required);
  OCMStub([field options]).andReturn(options);
  return field;
}

- (LCQReportConfigurationCategory *)categoryWithIdentifier:(NSString *)identifier title:(NSString *)title description:(NSString *)description children:(NSArray *)children fields:(NSArray *)fields {
  LCQReportConfigurationCategory *category = OCMClassMock([LCQReportConfigurationCategory class]);
  OCMStub([category identifier]).andReturn(identifier);
  OCMStub([category title]).andReturn(title);
  OCMStub([category categoryDescription]).andReturn(description);
  OCMStub([category children]).andReturn(children);
  OCMStub([category fields]).andReturn(fields);
  OCMStub([category isLeaf]).andReturn(children.count == 0);
  return category;
}

- (void)testgivenFullConfiguration$lcq_dictionaryRepresentation_thenShouldMatchFixture {
  LCQReportConfigurationCategory *refund = [self categoryWithIdentifier:@"checkout-refund" title:@"Refund" description:@"Refund issues" children:@[] fields:@[
    [self fieldWithKey:@"f_reason" type:LCQReportConfigurationFieldTypeDropdown label:@"Reason" placeholder:@"Pick one" required:YES options:@[
      [self optionWithKey:@"o_wrong_amount" label:@"Wrong amount"], [self optionWithKey:@"o_not_received" label:@"Not received"]]],
    [self fieldWithKey:@"f_items" type:LCQReportConfigurationFieldTypeCheckbox label:@"Items" placeholder:nil required:NO options:@[
      [self optionWithKey:@"o_item_a" label:@"Item A"], [self optionWithKey:@"o_item_b" label:@"Item B"]]],
    [self fieldWithKey:@"f_store" type:LCQReportConfigurationFieldTypeSearch label:@"Store" placeholder:@"Search stores" required:NO options:@[
      [self optionWithKey:@"o_store_1" label:@"Store 1"]]],
    [self fieldWithKey:@"f_details" type:LCQReportConfigurationFieldTypeText label:nil placeholder:@"Tell us more" required:NO options:@[]],
  ]];
  LCQReportConfigurationCategory *checkout = [self categoryWithIdentifier:@"checkout" title:@"Checkout" description:nil children:@[refund] fields:@[]];
  LCQReportConfigurationCategory *reportAProblem = [self categoryWithIdentifier:@"report-a-problem" title:@"Report a problem" description:@"Something is broken" children:@[checkout] fields:@[]];
  LCQReportConfigurationCategory *other = [self categoryWithIdentifier:@"other" title:@"Other" description:nil children:@[] fields:@[]];

  LCQReportConsent *shareLogs = OCMClassMock([LCQReportConsent class]);
  OCMStub([shareLogs key]).andReturn(@"c_share_logs");
  OCMStub([shareLogs consentDescription]).andReturn(@"Share logs");
  OCMStub([shareLogs isMandatory]).andReturn(YES);
  OCMStub([shareLogs isCheckedByDefault]).andReturn(NO);
  LCQReportConsent *contactMe = OCMClassMock([LCQReportConsent class]);
  OCMStub([contactMe key]).andReturn(@"c_contact_me");
  OCMStub([contactMe consentDescription]).andReturn(nil);
  OCMStub([contactMe isMandatory]).andReturn(NO);
  OCMStub([contactMe isCheckedByDefault]).andReturn(YES);

  NSMutableArray *extendedFields = [NSMutableArray array];
  NSArray *extendedSpecs = @[@[@"repro_steps", @"Steps to reproduce", @YES], @[@"actual_result", @"Actual result", @NO], @[@"expected_result", @"Expected result", @NO]];
  for (NSArray *spec in extendedSpecs) {
    LCQReportExtendedField *field = OCMClassMock([LCQReportExtendedField class]);
    OCMStub([field identifier]).andReturn(spec[0]);
    OCMStub([field title]).andReturn(spec[1]);
    OCMStub([field isRequired]).andReturn([spec[2] boolValue]);
    [extendedFields addObject:field];
  }

  LCQReportRequirements *requirements = OCMClassMock([LCQReportRequirements class]);
  OCMStub([requirements email]).andReturn(LCQReportEmailRequirementOptional);
  OCMStub([requirements identifiedEmail]).andReturn(@"identified@example.com");
  OCMStub([requirements commentMinLength]).andReturn(2);
  OCMStub([requirements commentMaxLength]).andReturn(4000);
  OCMStub([requirements consents]).andReturn((@[shareLogs, contactMe]));
  OCMStub([requirements extendedFields]).andReturn(extendedFields);
  OCMStub([requirements isScreenshotRequired]).andReturn(NO);

  LCQReportConfiguration *configuration = OCMClassMock([LCQReportConfiguration class]);
  OCMStub([configuration categories]).andReturn((@[reportAProblem, other]));
  OCMStub([configuration preselectedCategory]).andReturn(nil);
  OCMStub([configuration requirements]).andReturn(requirements);
  OCMStub([configuration lcq_dictionaryRepresentation]).andReturn(LCQRealDictionaryRepresentation([LCQReportConfiguration class], configuration));

  NSDictionary *expectedRefund = @{
    @"identifier": @"checkout-refund", @"title": @"Refund", @"description": @"Refund issues", @"leaf": @YES, @"children": @[],
    @"fields": @[
      @{@"key": @"f_reason", @"type": @"dropdown", @"label": @"Reason", @"placeholder": @"Pick one", @"required": @YES,
        @"options": @[@{@"key": @"o_wrong_amount", @"label": @"Wrong amount"}, @{@"key": @"o_not_received", @"label": @"Not received"}]},
      @{@"key": @"f_items", @"type": @"checkbox", @"label": @"Items", @"placeholder": [NSNull null], @"required": @NO,
        @"options": @[@{@"key": @"o_item_a", @"label": @"Item A"}, @{@"key": @"o_item_b", @"label": @"Item B"}]},
      @{@"key": @"f_store", @"type": @"search", @"label": @"Store", @"placeholder": @"Search stores", @"required": @NO,
        @"options": @[@{@"key": @"o_store_1", @"label": @"Store 1"}]},
      @{@"key": @"f_details", @"type": @"text", @"label": [NSNull null], @"placeholder": @"Tell us more", @"required": @NO, @"options": @[]},
    ],
  };
  NSDictionary *expectedCheckout = @{@"identifier": @"checkout", @"title": @"Checkout", @"description": [NSNull null], @"leaf": @NO, @"children": @[expectedRefund], @"fields": @[]};
  NSDictionary *expected = @{
    @"categories": @[
      @{@"identifier": @"report-a-problem", @"title": @"Report a problem", @"description": @"Something is broken", @"leaf": @NO, @"children": @[expectedCheckout], @"fields": @[]},
      @{@"identifier": @"other", @"title": @"Other", @"description": [NSNull null], @"leaf": @YES, @"children": @[], @"fields": @[]},
    ],
    @"preselectedCategory": [NSNull null],
    @"requirements": @{
      @"email": @"optional",
      @"identifiedEmail": @"identified@example.com",
      @"commentMinLength": @2,
      @"commentMaxLength": @4000,
      @"consents": @[
        @{@"key": @"c_share_logs", @"description": @"Share logs", @"mandatory": @YES, @"checkedByDefault": @NO},
        @{@"key": @"c_contact_me", @"description": [NSNull null], @"mandatory": @NO, @"checkedByDefault": @YES},
      ],
      @"extendedFields": @[
        @{@"id": @"repro_steps", @"label": @"Steps to reproduce", @"required": @YES},
        @{@"id": @"actual_result", @"label": @"Actual result", @"required": @NO},
        @{@"id": @"expected_result", @"label": @"Expected result", @"required": @NO},
      ],
      @"screenshotRequired": @NO,
    },
  };

  XCTAssertEqualObjects([configuration lcq_dictionaryRepresentation], expected);
}

- (void)testgivenScopedConfiguration$lcq_dictionaryRepresentation_thenShouldIncludePreselectedParent {
  // Categories narrowed to "checkout", parent "report-a-problem" preselected.
  LCQReportConfigurationCategory *refund = [self categoryWithIdentifier:@"checkout-refund" title:@"Refund" description:nil children:@[] fields:@[]];
  LCQReportConfigurationCategory *checkout = [self categoryWithIdentifier:@"checkout" title:@"Checkout" description:nil children:@[refund] fields:@[]];
  LCQReportConfigurationCategory *parent = [self categoryWithIdentifier:@"report-a-problem" title:@"Report a problem" description:@"Something is broken" children:@[checkout] fields:@[]];
  LCQReportRequirements *requirements = OCMClassMock([LCQReportRequirements class]);
  OCMStub([requirements email]).andReturn(LCQReportEmailRequirementHidden);
  OCMStub([requirements identifiedEmail]).andReturn(nil);
  OCMStub([requirements commentMinLength]).andReturn(0);
  OCMStub([requirements commentMaxLength]).andReturn(4000);
  OCMStub([requirements consents]).andReturn(@[]);
  OCMStub([requirements extendedFields]).andReturn(@[]);
  OCMStub([requirements isScreenshotRequired]).andReturn(YES);
  LCQReportConfiguration *configuration = OCMClassMock([LCQReportConfiguration class]);
  OCMStub([configuration categories]).andReturn(@[checkout]);
  OCMStub([configuration preselectedCategory]).andReturn(parent);
  OCMStub([configuration requirements]).andReturn(requirements);

  NSDictionary *dictionary = LCQRealDictionaryRepresentation([LCQReportConfiguration class], configuration);

  XCTAssertEqual([dictionary[@"categories"] count], 1);
  XCTAssertEqualObjects(dictionary[@"preselectedCategory"][@"identifier"], @"report-a-problem");
  XCTAssertEqualObjects(dictionary[@"preselectedCategory"][@"leaf"], @NO);
  XCTAssertEqualObjects(dictionary[@"preselectedCategory"][@"children"][0][@"children"][0][@"identifier"], @"checkout-refund");
  XCTAssertEqualObjects(dictionary[@"requirements"][@"email"], @"hidden");
  XCTAssertEqualObjects(dictionary[@"requirements"][@"identifiedEmail"], [NSNull null]);
  XCTAssertEqualObjects(dictionary[@"requirements"][@"screenshotRequired"], @YES);
}

- (void)testgivenConfiguration$getReportConfiguration_whenReady_thenShouldResolveDictionary {
  id mock = OCMClassMock([LCQBugReporting class]);
  LCQReportRequirements *requirements = OCMClassMock([LCQReportRequirements class]);
  OCMStub([requirements email]).andReturn(LCQReportEmailRequirementOptional);
  OCMStub([requirements consents]).andReturn(@[]);
  OCMStub([requirements extendedFields]).andReturn(@[]);
  LCQReportConfiguration *configuration = OCMClassMock([LCQReportConfiguration class]);
  OCMStub([configuration categories]).andReturn(@[]);
  OCMStub([configuration requirements]).andReturn(requirements);
  OCMStub([configuration lcq_dictionaryRepresentation]).andReturn(LCQRealDictionaryRepresentation([LCQReportConfiguration class], configuration));
  OCMStub(ClassMethod([mock getReportConfigurationForType:LCQBugReportingReportTypeBug completion:([OCMArg invokeBlockWithArgs:configuration, nil])]));
  XCTestExpectation *expectation = [self expectationWithDescription:@"resolved"];

  [self.luciqBridge getReportConfiguration:LCQBugReportingReportTypeBug resolve:^(id result) {
    XCTAssertEqualObjects(result[@"requirements"][@"email"], @"optional");
    XCTAssertEqualObjects(result[@"preselectedCategory"], [NSNull null]);
    [expectation fulfill];
  } reject:^(NSString *code, NSString *message, NSError *error) {
    XCTFail(@"should not reject: %@", code);
  }];

  [self waitForExpectationsWithTimeout:1 handler:nil];
}

- (void)testgivenNilConfiguration$getReportConfiguration_whenReady_thenShouldResolveNull {
  id mock = OCMClassMock([LCQBugReporting class]);
  OCMStub(ClassMethod([mock getReportConfigurationForType:LCQBugReportingReportTypeFeedback completion:([OCMArg invokeBlockWithArgs:[NSNull null], nil])]));
  XCTestExpectation *expectation = [self expectationWithDescription:@"resolved"];

  [self.luciqBridge getReportConfiguration:LCQBugReportingReportTypeFeedback resolve:^(id result) {
    XCTAssertNil(result);
    [expectation fulfill];
  } reject:^(NSString *code, NSString *message, NSError *error) {
    XCTFail(@"should not reject: %@", code);
  }];

  [self waitForExpectationsWithTimeout:1 handler:nil];
}

- (void)testgivenQueued$submitReport_whenResult_thenShouldResolveQueued {
  id mock = OCMClassMock([LCQBugReporting class]);
  LCQCustomReportResult *result = [self resultWithStatus:LCQCustomReportStatusQueued reason:LCQCustomReportNotSentReasonNotApplicable errors:@[]];
  OCMStub(ClassMethod([mock submitReport:[OCMArg checkWithBlock:^BOOL(LCQCustomReport *report) {
    return [report.comment isEqualToString:@"Refund was wrong"] && [report.categoryIdentifier isEqualToString:@"checkout-refund"];
  }] completion:([OCMArg invokeBlockWithArgs:result, nil])]));
  XCTestExpectation *expectation = [self expectationWithDescription:@"resolved"];

  [self.luciqBridge submitReport:LCQBugReportingReportTypeBug
                          report:@{@"comment": @"Refund was wrong", @"categoryIdentifier": @"checkout-refund", @"screenshot": @"currentScreen"}
                         resolve:^(id value) {
    XCTAssertEqualObjects(value, (@{@"status": @"queued", @"errors": @[]}));
    [expectation fulfill];
  } reject:^(NSString *code, NSString *message, NSError *error) {
    XCTFail(@"should not reject: %@", code);
  }];

  [self waitForExpectationsWithTimeout:1 handler:nil];
}

- (void)testgivenNilStrings$lcq_dictionaryRepresentation_thenShouldUseEmptyStringsInsteadOfThrowing {
  // The SDK declares these strings non-null; if one is nil anyway, the mapping must not throw.
  LCQReportConfigurationField *field = [self fieldWithKey:nil type:LCQReportConfigurationFieldTypeDropdown label:nil placeholder:nil required:NO options:@[
    [self optionWithKey:nil label:nil]]];
  LCQReportConfigurationCategory *category = [self categoryWithIdentifier:nil title:nil description:nil children:@[] fields:@[field]];
  LCQReportConsent *consent = OCMClassMock([LCQReportConsent class]);
  LCQReportExtendedField *extendedField = OCMClassMock([LCQReportExtendedField class]);
  LCQReportRequirements *requirements = OCMClassMock([LCQReportRequirements class]);
  OCMStub([requirements consents]).andReturn(@[consent]);
  OCMStub([requirements extendedFields]).andReturn(@[extendedField]);
  LCQReportConfiguration *configuration = OCMClassMock([LCQReportConfiguration class]);
  OCMStub([configuration categories]).andReturn(@[category]);
  OCMStub([configuration requirements]).andReturn(requirements);

  NSDictionary *dictionary = LCQRealDictionaryRepresentation([LCQReportConfiguration class], configuration);

  NSDictionary *mappedCategory = dictionary[@"categories"][0];
  XCTAssertEqualObjects(mappedCategory[@"identifier"], @"");
  XCTAssertEqualObjects(mappedCategory[@"title"], @"");
  XCTAssertEqualObjects(mappedCategory[@"fields"][0][@"key"], @"");
  XCTAssertEqualObjects(mappedCategory[@"fields"][0][@"options"][0], (@{@"key": @"", @"label": @""}));
  XCTAssertEqualObjects(dictionary[@"requirements"][@"consents"][0][@"key"], @"");
  XCTAssertEqualObjects(dictionary[@"requirements"][@"extendedFields"][0][@"id"], @"");
  XCTAssertEqualObjects(dictionary[@"requirements"][@"extendedFields"][0][@"label"], @"");
}

- (void)testgivenMappingThatThrows$getReportConfiguration_whenReady_thenShouldResolveNull {
  id mock = OCMClassMock([LCQBugReporting class]);
  LCQReportConfiguration *configuration = OCMClassMock([LCQReportConfiguration class]);
  OCMStub([configuration lcq_dictionaryRepresentation]).andThrow([NSException exceptionWithName:@"Boom" reason:nil userInfo:nil]);
  OCMStub(ClassMethod([mock getReportConfigurationForType:LCQBugReportingReportTypeBug completion:([OCMArg invokeBlockWithArgs:configuration, nil])]));
  XCTestExpectation *expectation = [self expectationWithDescription:@"resolved"];

  [self.luciqBridge getReportConfiguration:LCQBugReportingReportTypeBug resolve:^(id result) {
    XCTAssertNil(result);
    [expectation fulfill];
  } reject:^(NSString *code, NSString *message, NSError *error) {
    XCTFail(@"should not reject: %@", code);
  }];

  [self waitForExpectationsWithTimeout:1 handler:nil];
}

- (void)testgivenMappingThatThrows$submitReport_whenResult_thenShouldResolveUnavailable {
  id mock = OCMClassMock([LCQBugReporting class]);
  LCQCustomReportResult *result = OCMClassMock([LCQCustomReportResult class]);
  OCMStub([result lcq_dictionaryRepresentation]).andThrow([NSException exceptionWithName:@"Boom" reason:nil userInfo:nil]);
  OCMStub(ClassMethod([mock submitReport:[OCMArg any] completion:([OCMArg invokeBlockWithArgs:result, nil])]));
  XCTestExpectation *expectation = [self expectationWithDescription:@"resolved"];

  [self.luciqBridge submitReport:LCQBugReportingReportTypeBug report:@{@"comment": @"Refund was wrong"} resolve:^(id value) {
    XCTAssertEqualObjects(value, (@{@"status": @"notSent", @"notSentReason": @"unavailable", @"errors": @[]}));
    [expectation fulfill];
  } reject:^(NSString *code, NSString *message, NSError *error) {
    XCTFail(@"should not reject: %@", code);
  }];

  [self waitForExpectationsWithTimeout:1 handler:nil];
}

@end
