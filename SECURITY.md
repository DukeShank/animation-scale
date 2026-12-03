# Security

## Reporting a vulnerability

Please report security problems privately, not in a public issue: on this repository's page,
open the **Security** tab and choose **Report a vulnerability**. The report is visible only to
the maintainer until a fix is published.

Useful details: the app version (shown in the About dialog), Android version, phone model, and
the steps that show the problem. Please leave out serial numbers and other device identifiers.

## What counts

Animation Scale holds the `WRITE_SECURE_SETTINGS` permission. Its safety rule is that it writes
only the three animation scale settings, and only the values Off, 0.5x and 1x. Relevant reports
include anything that makes the app write another setting or another value, anything that lets
another app or an outside input start such a write, and any network access or data collection
by the app.

## Supported versions

Only the latest release receives fixes.

## Response

This is a one-person project, maintained in spare time. There is no guaranteed response time;
reports are read and answered as soon as possible.
