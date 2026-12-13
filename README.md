# DJI-FCC-HACK

A simple Android app that sends an FCC-mode command to compatible DJI remotes.

<img src=".github/light.webp" alt="app" width="200"/><img src=".github/dark.webp" alt="app" width="200"/>

> [!WARNING]
> Results depend on the remote, drone and firmware. Reports include both successes and failures with RC-N1 and RC-N3. Screen-equipped controllers are not supported. Follow local radio and aviation regulations.
>
> **There is no known reliable undo.** Some users report FCC mode persists after restarting or refreshing firmware ([#14](https://github.com/M4TH1EU/DJI-FCC-HACK/issues/14), [#28](https://github.com/M4TH1EU/DJI-FCC-HACK/issues/28)). Do not use the app if you may need to restore CE mode.

## How to use

Download the latest release from the [releases page](https://github.com/M4TH1EU/DJI-FCC-HACK/releases) and install it on your Android device.

> [!IMPORTANT]
> The command may need to be repeated after restarting, but some users report it persists. A successful USB write does **not** verify that FCC mode is active.

Then follow these steps:

1. Turn on the drone and remote and wait a few seconds for them to connect.
2. Connect your phone to the **bottom** USB port of the remote.
3. Click on 'Send FCC Patch'.
4. Disconnect your phone from the bottom USB port of the remote and connect it to the **top** USB port.
5. Check the Transmission tab in DJI Fly. The app cannot verify whether the drone accepted the command.

## Compatibility

The app supports Android 8 and above. A phone with USB host/OTG support and a USB data cable is required. Some phones require OTG to be enabled in settings.

**Tested on the following drones:**

* DJI Mavic Air 2
* DJI Mini 4K
* DJI Mini 2
* DJI Air 2S
* DJI Neo 2
* DJI Flip
* DJI Mini 2 SE
* DJI Mini 5 Pro with RC-N3 (mixed reports, [#27](https://github.com/M4TH1EU/DJI-FCC-HACK/issues/27), [#21](https://github.com/M4TH1EU/DJI-FCC-HACK/issues/21), [#37](https://github.com/M4TH1EU/DJI-FCC-HACK/issues/37))
* DJI Lito X1 with RC-N3 (mixed reports, [#34](https://github.com/M4TH1EU/DJI-FCC-HACK/issues/34))

These are community reports, not guarantees for every firmware or phone. Neo 2 users have reported both firmware-dependent failure and persistence after reboot ([#25](https://github.com/M4TH1EU/DJI-FCC-HACK/issues/25), [#28](https://github.com/M4TH1EU/DJI-FCC-HACK/issues/28)).
> [!WARNING]
> Many people reported that this hack doesn't work with the Mini 3, if anyone finds a working hack I could take a look at reverse-engineering it. 

> [!NOTE]
> Please let me know if you have tested this app on another drone so I can update this README.

## How do I know if it worked?

Open the DJI Fly app and go to the Transmission tab. Look at the horizontal bar around -90 dBm:

* If it lines up with the 1km mark, your drone is in CE mode.
* If it falls below the 1km mark, your drone is in FCC mode.

*Check the images below for reference.*

| FCC                           | CE                          |
| ----------------------------- | --------------------------- |
| ![fcc.webp](.github/fcc.webp) | ![ce.webp](.github/ce.webp) |

## FAQ

### Does this work on iOS?

No, this app is only available for Android.

### Does this work on DJI Smart Controller?

Screen-equipped controllers such as RC 2 and RC Pro are not supported. Some RC-N3 users report success, but results are mixed.

### Does this work on DJI XYZ drone?

Maybe? Give it a try and let me know so I can update this README.

### How does this work?

This app simply sends a command to the remote to switch to FCC mode over the USB port.

### Can I use this app to switch back to CE mode?

No. Restarting sometimes restores CE, but multiple users report that FCC mode persists even after restarting or refreshing firmware. No reliable reversal is known.

### Does this remove altitude restrictions?

No. The command only attempts to change the radio mode; it does not alter altitude limits.

### The remote is not detected

Connect the powered-on remote's **bottom** port to the phone with an OTG-capable data cable, enable OTG in the phone's settings if available, and grant USB permission. Try toggling OTG, another data cable or another Android phone, then tap refresh. The top port working with DJI Fly does not prove the bottom-port OTG connection works. If Android itself cannot see the device, an app update may not fix the phone's USB host behavior.

### The command was sent but DJI Fly still shows CE

Sending the bytes only confirms a USB write, not that the firmware accepted the command. Check the drone, controller and DJI Fly firmware versions and compare the Transmission tab; some combinations are reported not to work. See [issue triage](ISSUE_TRIAGE.md) for known reports.

## Goggles Support
>[!WARNING]
> This app is not related to the following FCC file-based hacks for goggles; they are included here for reference only.

Steps to enable higher power output for DJI Goggles:

**DJI Goggles V1/V2**

* Create a text file named `naco_pwr.txt` with content: `pwr_2`
* Copy it to a microSD card
* Power on Goggles and Air Unit, wait for camera image
* Insert SD card into Goggles and restart

**DJI Goggles 2 / Goggles 3**

* Create an empty file named `ham_cfg_support` (no extension)
* Copy it to a microSD card
* Insert SD card into Goggles
* Power on Goggles

## Air Units
>[!WARNING]
> This app is not related to the following FCC file-based hacks for air units; they are included here for reference only.

Steps to enable FCC mode on DJI video transmitters:

**Air Unit V1**

* Create `naco_pwr.txt` with `pwr_2` inside
* Copy to microSD card, insert into Air Unit
* Power on

**Vista**

* Create `naco_pwr.txt` with `pwr_2` inside
* Power on Vista and connect via USB
* Copy file to Vista storage when it appears
* Power cycle the unit

**Air Unit O3**

* Create empty file `ham_cfg_support`
* Connect O3 via USB
* Copy to O3 storage
* Power cycle

## Credits

This app is based on the work of [galbb](https://mavicpilots.com/members/galbb.148459/) on the [MavicPilots forum](https://mavicpilots.com/threads/mavic-air-2-switch-to-fcc-mode-using-an-android-app.115027/).
