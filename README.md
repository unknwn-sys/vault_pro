# PrivacyVaultPro - Android Application

A privacy-focused Android application with biometric authentication, TOTP support, and secure data storage.

## Project Overview

- **App Name:** PrivacyVaultPro
- **Package:** com.privacyvaultpro
- **Minimum SDK:** 29 (Android 10)
- **Target SDK:** 35 (Android 15)
- **Language:** Kotlin
- **UI Framework:** Jetpack Compose
- **Build System:** Gradle 8.7.3

## Key Features

- Biometric authentication
- TOTP (Time-based One-Time Password) support
- Encrypted data storage
- Room database with local data persistence
- Material Design 3 UI
- Work scheduling with WorkManager
- Dependency Injection via Hilt

## Prerequisites for Building on Kali Linux

### 1. Java Development Kit (JDK 21+)

```bash
# Install OpenJDK 21
sudo apt update
sudo apt install -y openjdk-21-jdk-headless

# Verify installation
java -version
# Expected: openjdk version "21.x.x"

# Set JAVA_HOME environment variable
export JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64
echo "export JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64" >> ~/.bashrc
source ~/.bashrc
```

### 2. Android SDK

```bash
# Install required dependencies
sudo apt install -y unzip wget libgl1-mesa-glx lib32z1 lib32stdc++6

# Create SDK directory
mkdir -p ~/Android/sdk
cd ~/Android/sdk

# Download SDK Command-Line Tools
wget https://dl.google.com/android/repository/commandlinetools-linux-11076708_latest.zip

# Extract and organize
unzip commandlinetools-linux-*_latest.zip
mkdir -p cmdline-tools
mv cmdline-tools cmdline-tools/latest
# Note: The folder structure should be: ~/Android/sdk/cmdline-tools/latest/bin/

# Set ANDROID_HOME environment variable
export ANDROID_HOME=$HOME/Android/sdk
export PATH=$PATH:$ANDROID_HOME/cmdline-tools/latest/bin:$ANDROID_HOME/platform-tools
echo "export ANDROID_HOME=$HOME/Android/sdk" >> ~/.bashrc
echo "export PATH=$PATH:$ANDROID_HOME/cmdline-tools/latest/bin:$ANDROID_HOME/platform-tools" >> ~/.bashrc
source ~/.bashrc

# Accept Android SDK licenses
yes | sdkmanager --licenses

# Install required SDK components
sdkmanager "platform-tools"
sdkmanager "platforms;android-35"
sdkmanager "platforms;android-34"
sdkmanager "build-tools;35.0.0"
sdkmanager "ndk;27.0.12077973"  # Optional, for native code
```

### 3. Verify Environment Setup

```bash
# Check environment variables
echo $JAVA_HOME
echo $ANDROID_HOME

# Verify commands
which java
which sdkmanager
which adb
```

## Building on Kali Linux - Terminal Only

### Option 1: Using the Build Script (Recommended)

A convenient build script is provided to automate the entire process:

```bash
# Make the script executable
chmod +x build.sh

# Run the build script
./build.sh

# For clean rebuild
./build.sh clean

# For release build (requires keystore setup)
# ./build.sh release  # See keystore configuration below
```

### Option 2: Manual Terminal Build

#### Debug Build

```bash
# Navigate to project directory
cd /home/ben/Desktop/app

# Build debug APK
./gradlew clean assembleDebug

# APK location: app/build/outputs/apk/debug/app-debug.apk
```

#### Release Build (with Proguard obfuscation)

Release builds require signing configuration. Set up your keystore first:

```bash
# Generate a keystore (one-time setup)
keytool -genkey -v -keystore ~/my-release-key.keystore \
  -keyalg RSA -keysize 2048 -validity 10000 -alias my-key-alias

# Export keystore path and credentials to gradle.properties
echo "PVP_RELEASE_STORE_FILE=$HOME/my-release-key.keystore" >> gradle.properties
echo "PVP_RELEASE_STORE_PASSWORD=YOUR_KEYSTORE_PASSWORD" >> gradle.properties
echo "PVP_RELEASE_KEY_ALIAS=my-key-alias" >> gradle.properties
echo "PVP_RELEASE_KEY_PASSWORD=YOUR_KEY_PASSWORD" >> gradle.properties

# Build release APK
./gradlew clean assembleRelease

# APK location: app/build/outputs/apk/release/app-release.apk
```

### Common Gradle Commands

```bash
# Clean build artifacts
./gradlew clean

# Build only (no test)
./gradlew build

# Run unit tests
./gradlew test

# Run instrumentation tests (requires emulator/device)
./gradlew connectedAndroidTest

# Check dependencies
./gradlew dependencies

# View build information
./gradlew properties

# Lint check
./gradlew lint

# Generate build reports
./gradlew build --info
```

## Installing & Running the APK

### On Physical Device via USB

```bash
# Enable USB debugging on your Android device
# Settings > Developer options > USB debugging (enable)
# Connect device via USB

# Verify device connection
adb devices

# Install APK
adb install app/build/outputs/apk/debug/app-debug.apk

# Or for release build
adb install app/build/outputs/apk/release/app-release.apk

# Launch the app
adb shell am start -n com.privacyvaultpro/.MainActivity
```

### On Android Emulator

```bash
# List available emulators
emulator -list-avds

# Start an emulator
emulator -avd emulator_name &

# Wait for emulator to boot, then install
adb install app/build/outputs/apk/debug/app-debug.apk
```

## Project Structure

```
app/
├── src/main/
│   ├── java/com/privacyvaultpro/
│   │   ├── MainActivity.kt              # Main activity entry point
│   │   ├── PrivacyVaultApp.kt           # Application class
│   │   ├── backup/                      # Backup functionality
│   │   ├── data/                        # Local database & repositories
│   │   ├── di/                          # Dependency injection modules
│   │   ├── domain/                      # Business logic & models
│   │   ├── security/                    # Cryptography utilities
│   │   ├── totp/                        # TOTP implementation
│   │   ├── ui/                          # UI screens & components
│   │   ├── viewmodel/                   # ViewModels
│   │   └── worker/                      # Background tasks
│   ├── AndroidManifest.xml
│   └── res/                             # Resources (strings, styles, layouts)
└── build.gradle.kts                     # Module-level build configuration
```

## Troubleshooting

### Gradle Build Issues

```bash
# Clear Gradle cache
rm -rf ~/.gradle/caches

# Rebuild Gradle wrapper
./gradlew wrapper --gradle-version 8.7.3

# Verbose output for debugging
./gradlew assembleDebug --stacktrace --info
```

### Android SDK Issues

```bash
# Update SDK components
sdkmanager --update

# List installed packages
sdkmanager --list

# Accept all licenses again
yes | sdkmanager --licenses
```

### Memory Issues during Build

Edit `gradle.properties`:
```properties
org.gradle.jvmargs=-Xmx4096m -XX:MaxPermSize=1024m
```

### Kotlin Compilation Issues

Ensure correct JDK version is being used:
```bash
./gradlew -Dorg.gradle.java.home=/usr/lib/jvm/java-21-openjdk-amd64 assembleDebug
```

## Dependencies Overview

### Core Android
- AndroidX Core, Lifecycle, Biometric
- Jetpack Compose & Material 3

### Networking & Storage
- Room Database
- DataStore Preferences
- WorkManager

### Dependency Injection
- Dagger Hilt

### Testing
- JUnit 4
- AndroidX Test
- Kotlin Coroutines Test

## Development Workflow

```bash
# 1. Make code changes
# 2. Run lint to check for issues
./gradlew lint

# 3. Run unit tests
./gradlew test

# 4. Build debug APK
./gradlew assembleDebug

# 5. Install on device/emulator
adb install app/build/outputs/apk/debug/app-debug.apk

# 6. View app logs
adb logcat
```

## Building for Release

**Important:** Never commit keystores or passwords to version control.

```bash
# Create a secure location for keystore
mkdir -p ~/.android/keystores

# Generate keystore with strong password
keytool -genkey -v \
  -keystore ~/.android/keystores/pvp-release.keystore \
  -keyalg RSA -keysize 4096 -validity 10000 \
  -alias pvp-release-key

# Store credentials in a secure local gradle.properties (not in git)
cat >> ~/.gradle/gradle.properties << 'EOF'
PVP_RELEASE_STORE_FILE=~/.android/keystores/pvp-release.keystore
PVP_RELEASE_STORE_PASSWORD=your_keystore_password
PVP_RELEASE_KEY_ALIAS=pvp-release-key
PVP_RELEASE_KEY_PASSWORD=your_key_password
EOF

# Build release APK
./gradlew assembleRelease

# Verify APK signature
jarsigner -verify -verbose app/build/outputs/apk/release/app-release.apk
```

## Notes

- **API Level:** Target Android 15 (API 35) with minimum support for Android 10 (API 29)
- **Proguard:** Release builds include code obfuscation via ProGuard
- **Security:** Sensitive credentials should be stored in `~/.gradle/gradle.properties`, never in the repository
- **Testing:** Run tests frequently during development to catch issues early

## Support

For issues or questions about the build process, check:
1. Java/JDK version compatibility
2. Android SDK installation completeness
3. Environment variables (`JAVA_HOME`, `ANDROID_HOME`, `PATH`)
4. Gradle wrapper compatibility

---

**Last Updated:** May 2026  
**Gradle Version:** 8.7.3  
**Kotlin Version:** 2.0.21  
**Compose Version:** Latest BOM (2024.12.01)
