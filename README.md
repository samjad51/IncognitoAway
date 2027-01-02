# Keep It Blocked
A Incognito Tab Blocker and Web Filter and App Blocker for Android.
The app is catered towards parents wanting to safeguard their children from inappropriate content on the internet and is also for users who are struggling with internet addiction and wanting to block adult content on their devices.

Right now the repo is only android, but we are wanting to expand to ios and desktop.

This monorepo contains:
* src/KeepItBlocked.Android - Android app
* src/Client - website
* src/Api - .NET API, hosted on AWS Lambda
* src/Dtos - the API's request and response types
* infrastructure - AWS CDK stacks

Most have their own README. To run everything locally, start with src/Api/README.md.
