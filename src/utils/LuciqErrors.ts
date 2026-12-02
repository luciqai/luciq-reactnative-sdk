/** The `code` of the error a Luciq API rejects with when its input is malformed. */
export const LCQ_INVALID_ARGUMENT = 'LCQ_INVALID_ARGUMENT';

/**
 * The error a Luciq API rejects with when its input is malformed (for example an
 * unknown `ReportType`). Everything the native SDK reports is a resolved Promise.
 */
export class LuciqInvalidArgumentError extends Error {
  readonly code = LCQ_INVALID_ARGUMENT;

  constructor(message: string) {
    super(message);
    this.name = 'LuciqInvalidArgumentError';
  }
}
