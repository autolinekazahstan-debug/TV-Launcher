# CAR TUNING KZ TV — Android TV / TV Box smoke test

Run this checklist on the exact APK produced by the workflow before calling a milestone device-verified.

## Install and first launch
- [ ] Install the debug APK on a clean Android TV / TV Box profile.
- [ ] Confirm the launcher opens without a crash and can be selected as the Home app.
- [ ] Confirm the first-run shelf is created and lists installed launchable apps.
- [ ] Confirm the screen is readable at the device's native 720p or 1080p output.

## Remote / D-pad navigation
- [ ] Move through the header, hero action, shelf controls, app cards, and library using only the remote.
- [ ] Confirm focused cards and pills have a visible gold focus indicator.
- [ ] Confirm the Home navigation item receives initial focus after launch.
- [ ] Focus app search, enter text with the remote keyboard, press Back once to clear the query, and press Back again while scrolled down to return to the top.
- [ ] Press OK on an app card and confirm the intended app launches.
- [ ] Use Back from a launched app and confirm the launcher returns normally.
- [ ] Confirm no focused control is clipped at the screen edges.

## Shelf constructor
- [ ] Create a shelf and confirm it appears in the shelf selector.
- [ ] Rename the selected shelf and confirm the new name is shown.
- [ ] Add and remove installed apps; confirm the visible row updates.
- [ ] Hide and show a shelf; confirm hidden shelves are absent from the home display and can be restored.
- [ ] Move a shelf up and down; confirm the rendered order changes.
- [ ] Delete a shelf; confirm it stays deleted after restarting the launcher.
- [ ] Force-stop and relaunch; confirm names, order, visibility, and app membership persist.

## Localization and resilience
- [ ] Switch Android language to Russian and inspect shelf controls and hero text.
- [ ] Switch Android language to Kazakh and inspect shelf controls and hero text.
- [ ] Test with no network; confirm the launcher still opens and installed apps remain usable.
- [ ] Test with few installed apps and with a large app list; confirm scrolling remains responsive.

## Result record
- Device / Android version:
- Display resolution:
- APK workflow run / commit:
- Tester:
- Date:
- Result / issues:
