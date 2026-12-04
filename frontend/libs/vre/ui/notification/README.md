# @dasch-swiss/vre/ui/notification

Two services the app uses to tell the user what is going on; no UI components:

- `NotificationService` opens the success and error snackbars.
- `UpdateRetryStatusService` counts the requests being resent while DSP-API is updated.
  `UpdateBannerComponent` in `vre/ui/ui` shows its notice while the count is above zero.

## Running unit tests

Run `just test //frontend/libs/vre/ui/notification/...` to execute the unit tests.
