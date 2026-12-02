import React, { useState } from 'react';

import { BugReporting, ReportType, type CustomReport } from '@luciq/react-native';
import { Button, Input, ScrollView, Text, VStack } from 'native-base';

import { Screen } from '../../components/Screen';

const template: CustomReport = {
  reportType: ReportType.bug,
  comment: 'Something is wrong',
  email: null,
  categoryIdentifier: null,
  answers: {},
  consents: {},
  extendedFields: {},
  screenshot: 'currentScreen',
};

/**
 * Tries the custom report APIs: the categories scope, the report configuration
 * and a headless submit of the report typed below as JSON.
 */
export const CustomReportScreen: React.FC = () => {
  const [scope, setScope] = useState('');
  const [report, setReport] = useState(JSON.stringify(template, null, 2));
  const [output, setOutput] = useState('');

  // Shows what the call resolved, or the code and message it rejected with.
  const run = (call: () => unknown) =>
    Promise.resolve()
      .then(call)
      .then(
        (value) => setOutput(JSON.stringify(value, null, 2)),
        (error) => setOutput(`${error.code ?? error.name}: ${error.message}`),
      );

  const setCategoriesScope = () => {
    const identifiers = scope
      .split(',')
      .map((identifier) => identifier.trim())
      .filter(Boolean);
    BugReporting.setReportCategoriesScope(identifiers);
    return { scope: identifiers };
  };

  return (
    <ScrollView flex={1} bg="gray.100">
      <Screen>
        <VStack space={3}>
          <Input
            placeholder="Category identifiers, comma separated (empty: all)"
            value={scope}
            onChangeText={setScope}
            autoCapitalize="none"
            autoCorrect={false}
            testID="id_custom_report_scope"
          />
          <Button onPress={() => run(setCategoriesScope)} testID="id_custom_report_set_scope">
            Set categories scope
          </Button>
          <Text fontSize="xs">
            Report types: {[ReportType.bug, ReportType.feedback, ReportType.question].join(', ')}
          </Text>
          <Input
            value={report}
            onChangeText={setReport}
            multiline={true}
            autoCapitalize="none"
            autoCorrect={false}
            testID="id_custom_report_json"
          />
          <Button
            onPress={() =>
              run(() => BugReporting.getReportConfiguration(JSON.parse(report).reportType))
            }
            testID="id_custom_report_configuration">
            Get report configuration
          </Button>
          <Button
            onPress={() => run(() => BugReporting.submitReport(JSON.parse(report)))}
            testID="id_custom_report_submit">
            Submit report
          </Button>
          <Text fontSize="xs" testID="id_custom_report_output">
            {output}
          </Text>
        </VStack>
      </Screen>
    </ScrollView>
  );
};
