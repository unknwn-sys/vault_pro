#!/bin/zsh

###############################################################################
# PrivacyVaultPro Build Script for Kali Linux (Terminal Only)
# This script automates the entire Android build process without Android Studio
# Compatible with: zsh, bash
###############################################################################

set -e  # Exit on error

# Colors for output
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
BLUE='\033[0;34m'
NC='\033[0m' # No Color

# Script variables
PROJECT_DIR="${0:a:h}"  # zsh-compatible way to get script directory
if [ -z "$PROJECT_DIR" ] || [ "$PROJECT_DIR" = "/" ]; then
    PROJECT_DIR="$(cd "$(dirname "$0")" && pwd)"  # Fallback for bash compatibility
fi
APP_MODULE="$PROJECT_DIR/app"
BUILD_DIR="$APP_MODULE/build"
OUTPUT_DIR="$BUILD_DIR/outputs/apk"
DEBUG_APK="$OUTPUT_DIR/debug/app-debug.apk"
RELEASE_APK="$OUTPUT_DIR/release/app-release.apk"
BUILD_TYPE="debug"
SHOW_HELP=false

###############################################################################
# Functions
###############################################################################

print_header() {
    echo -e "${BLUE}======================================${NC}"
    echo -e "${BLUE}$1${NC}"
    echo -e "${BLUE}======================================${NC}"
}

print_success() {
    echo -e "${GREEN}✓ $1${NC}"
}

print_error() {
    echo -e "${RED}✗ $1${NC}"
}

print_warning() {
    echo -e "${YELLOW}⚠ $1${NC}"
}

print_info() {
    echo -e "${BLUE}ℹ $1${NC}"
}

setup_environment() {
    export GRADLE_USER_HOME="${GRADLE_USER_HOME:-$PROJECT_DIR/.gradle}"

    # Auto-detect and export JAVA_HOME if not set
    if [ -z "$JAVA_HOME" ]; then
        if [ -d /usr/lib/jvm/java-21-openjdk-amd64 ]; then
            JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64
        else
            JAVA_HOME=$(find /usr/lib/jvm -name "java-*-openjdk-amd64" 2>/dev/null | sort -V | tail -n 1)
        fi
        if [ -z "$JAVA_HOME" ]; then
            JAVA_HOME=$(find /usr/lib/jvm -name "java-*-openjdk*" 2>/dev/null | head -n 1)
        fi
        if [ -n "$JAVA_HOME" ]; then
            export JAVA_HOME
        fi
    fi
    
    # Auto-detect and export ANDROID_HOME if not set
    if [ -z "$ANDROID_HOME" ]; then
        if [ -d "$HOME/Android/sdk" ]; then
            export ANDROID_HOME="$HOME/Android/sdk"
        fi
    fi
    
    # Add to PATH if not already there
    if [ -n "$ANDROID_HOME" ]; then
        if [[ ":$PATH:" != *":$ANDROID_HOME/cmdline-tools/latest/bin:"* ]]; then
            export PATH="$PATH:$ANDROID_HOME/cmdline-tools/latest/bin:$ANDROID_HOME/platform-tools"
        fi
    fi
}

save_environment_vars() {
    # Optionally save environment variables to ~/.zshrc for permanent use
    local zshrc="$HOME/.zshrc"
    local response
    
    # Check if already in zshrc
    if grep -q "JAVA_HOME.*java.*openjdk" "$zshrc" 2>/dev/null && \
       grep -q "ANDROID_HOME.*Android/sdk" "$zshrc" 2>/dev/null; then
        return  # Already set in zshrc
    fi
    
    # Prompt user to save permanently
    if [ -n "$JAVA_HOME" ] || [ -n "$ANDROID_HOME" ]; then
        echo ""
        print_info "Environment variables detected:"
        [ -n "$JAVA_HOME" ] && echo "  JAVA_HOME=$JAVA_HOME"
        [ -n "$ANDROID_HOME" ] && echo "  ANDROID_HOME=$ANDROID_HOME"
        echo ""
        echo -n "Save to ~/.zshrc for future use? (y/n): "
        read response
        if [[ "$response" =~ ^[Yy]$ ]]; then
            {
                [ -n "$JAVA_HOME" ] && ! grep -q "export JAVA_HOME" "$zshrc" && echo "export JAVA_HOME=$JAVA_HOME"
                [ -n "$ANDROID_HOME" ] && ! grep -q "export ANDROID_HOME" "$zshrc" && echo "export ANDROID_HOME=$ANDROID_HOME"
                echo "export PATH=\$PATH:\$ANDROID_HOME/cmdline-tools/latest/bin:\$ANDROID_HOME/platform-tools"
            } >> "$zshrc"
            print_success "Environment variables saved to ~/.zshrc"
            print_info "Run: source ~/.zshrc or exec zsh"
        fi
    fi
}

check_prerequisites() {
    print_header "Checking Prerequisites"
    
    # Setup environment variables
    setup_environment
    
    local missing_tools=false
    
    # Check Java
    if ! command -v java &> /dev/null; then
        print_error "Java JDK not found"
        echo "Install with: sudo apt install -y openjdk-21-jdk-headless"
        missing_tools=true
    else
        local java_version=$(java -version 2>&1 | head -n 1)
        print_success "Java found: $java_version"
    fi
    
    # Check JAVA_HOME
    if [ -z "$JAVA_HOME" ]; then
        print_error "JAVA_HOME could not be determined"
        echo "Set manually: export JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64"
        missing_tools=true
    else
        print_success "JAVA_HOME: $JAVA_HOME"
    fi
    
    # Check ANDROID_HOME
    if [ -z "$ANDROID_HOME" ]; then
        print_error "Android SDK not found in $HOME/Android/sdk"
        echo "Install Android SDK:"
        echo "  mkdir -p ~/Android/sdk"
        echo "  # Download and setup SDK from https://developer.android.com/tools"
        missing_tools=true
    else
        print_success "ANDROID_HOME: $ANDROID_HOME"
    fi
    
    # Check if gradlew exists and is executable
    if [ ! -f "$PROJECT_DIR/gradlew" ]; then
        print_error "gradlew not found in $PROJECT_DIR"
        missing_tools=true
    else
        print_success "gradlew found"
    fi
    
    if [ "$missing_tools" = true ]; then
        print_error "Missing required tools. Please install missing components."
        exit 1
    fi
    
    # Offer to save environment variables permanently
    save_environment_vars
}

show_help() {
    cat << 'HELP_EOF'
PrivacyVaultPro - Android Build Script

Usage:
    ./build.sh [OPTIONS]

Options:
    debug               Build debug APK (default)
    release             Build release APK (requires keystore configuration)
    clean               Remove all build artifacts
    test                Run unit tests
    lint                Run lint checks
    install             Build and install debug APK on connected device
    help                Show this help message

Examples:
    ./build.sh                      # Build debug APK
    ./build.sh debug                # Same as above
    ./build.sh release              # Build release APK
    ./build.sh clean                # Clean build artifacts
    ./build.sh test                 # Run tests
    ./build.sh install              # Build and install on device

Prerequisites:
    - Java Development Kit 21+
    - Android SDK (API 35 or higher)
    - ADB (for device installation)
    - USB debugging enabled (for device installation)

Environment Variables:
    JAVA_HOME          Path to Java installation
    ANDROID_HOME       Path to Android SDK

Release Build Setup:
    To build release APK, configure in gradle.properties:
    
    PVP_RELEASE_STORE_FILE=path/to/keystore
    PVP_RELEASE_STORE_PASSWORD=keystore_password
    PVP_RELEASE_KEY_ALIAS=key_alias
    PVP_RELEASE_KEY_PASSWORD=key_password

For more information:
    See README.md for detailed setup and troubleshooting

HELP_EOF
}

clean_build() {
    print_header "Cleaning Build Artifacts"
    "$PROJECT_DIR/gradlew" -p "$PROJECT_DIR" :app:clean
    print_success "Build artifacts cleaned"
}

build_debug() {
    print_header "Building Debug APK"
    
    print_info "Running: ./gradlew :app:assembleDebug"
    "$PROJECT_DIR/gradlew" -p "$PROJECT_DIR" :app:assembleDebug
    
    if [ -f "$DEBUG_APK" ]; then
        print_success "Debug APK built successfully"
        echo ""
        print_info "APK Location: $DEBUG_APK"
        local apk_size=$(du -h "$DEBUG_APK" | cut -f1)
        print_info "APK Size: $apk_size"
    else
        print_error "Debug APK not found. Build may have failed."
        exit 1
    fi
}

build_release() {
    print_header "Building Release APK"
    
    # Check if release signing config is set
    if ! grep -q "PVP_RELEASE_STORE_FILE" "$PROJECT_DIR/gradle.properties" 2>/dev/null; then
        print_error "Release signing not configured"
        echo ""
        echo "To build release APK, add to gradle.properties:"
        echo "  PVP_RELEASE_STORE_FILE=/path/to/keystore"
        echo "  PVP_RELEASE_STORE_PASSWORD=password"
        echo "  PVP_RELEASE_KEY_ALIAS=alias"
        echo "  PVP_RELEASE_KEY_PASSWORD=password"
        echo ""
        echo "Or in ~/.gradle/gradle.properties for security"
        exit 1
    fi
    
    print_info "Running: ./gradlew :app:assembleRelease"
    "$PROJECT_DIR/gradlew" -p "$PROJECT_DIR" :app:assembleRelease
    
    if [ -f "$RELEASE_APK" ]; then
        print_success "Release APK built successfully"
        echo ""
        print_info "APK Location: $RELEASE_APK"
        local apk_size=$(du -h "$RELEASE_APK" | cut -f1)
        print_info "APK Size: $apk_size"
        print_info "This release APK is minified and obfuscated with ProGuard"
    else
        print_error "Release APK not found. Build may have failed."
        exit 1
    fi
}

run_tests() {
    print_header "Running Unit Tests"
    
    print_info "Running: ./gradlew :app:test"
    "$PROJECT_DIR/gradlew" -p "$PROJECT_DIR" :app:test
    
    print_success "Unit tests completed"
}

run_lint() {
    print_header "Running Lint Checks"
    
    print_info "Running: ./gradlew :app:lint"
    "$PROJECT_DIR/gradlew" -p "$PROJECT_DIR" :app:lint
    
    local lint_report="$BUILD_DIR/reports/lint-results.html"
    if [ -f "$lint_report" ]; then
        print_success "Lint check completed"
        print_info "Report: $lint_report"
    fi
}

install_debug() {
    print_header "Installing Debug APK on Device"
    
    # First build if APK doesn't exist
    if [ ! -f "$DEBUG_APK" ]; then
        print_warning "Debug APK not found. Building..."
        build_debug
    fi
    
    # Check if adb is available
    if ! command -v adb &> /dev/null; then
        print_error "adb command not found"
        echo "Ensure Android SDK platform-tools are installed and in PATH"
        exit 1
    fi
    
    # Check for connected devices
    print_info "Checking for connected devices..."
    local devices=$(adb devices | grep -v "List of attached" | grep -v "^$" | grep -v "daemon" | cut -f1)
    
    if [ -z "$devices" ]; then
        print_error "No devices found"
        echo "Connect an Android device with USB debugging enabled"
        echo "Or start an Android emulator"
        exit 1
    fi
    
    print_success "Connected devices found"
    
    # Install APK
    print_info "Installing APK..."
    adb install -r "$DEBUG_APK"
    
    if [ $? -eq 0 ]; then
        print_success "APK installed successfully"
        print_info "Launching app..."
        adb shell am start -n com.privacyvaultpro.debug/.MainActivity
        print_success "App launched"
    else
        print_error "Installation failed"
        exit 1
    fi
}

show_build_info() {
    print_header "Build Information"
    
    echo -e "${BLUE}Project Directory:${NC} $PROJECT_DIR"
    echo -e "${BLUE}App Module:${NC} $APP_MODULE"
    echo -e "${BLUE}Build Output:${NC} $OUTPUT_DIR"
    echo ""
    echo -e "${BLUE}Build Artifacts:${NC}"
    [ -f "$DEBUG_APK" ] && echo -e "  ${GREEN}✓${NC} Debug APK: $(du -h "$DEBUG_APK" | cut -f1)" || echo -e "  ${RED}✗${NC} Debug APK: Not built"
    [ -f "$RELEASE_APK" ] && echo -e "  ${GREEN}✓${NC} Release APK: $(du -h "$RELEASE_APK" | cut -f1)" || echo -e "  ${RED}✗${NC} Release APK: Not built"
    echo ""
}

###############################################################################
# Main Script
###############################################################################

main() {
    # Print banner
    echo -e "${BLUE}"
    echo "╔═══════════════════════════════════════════════════════════════╗"
    echo "║       PrivacyVaultPro - Android Build Script (Kali Linux)    ║"
    echo "╚═══════════════════════════════════════════════════════════════╝"
    echo -e "${NC}"
    echo ""
    
    # Parse command line arguments
    case "${1:-debug}" in
        debug)
            check_prerequisites
            build_debug
            show_build_info
            ;;
        release)
            check_prerequisites
            build_release
            show_build_info
            ;;
        clean)
            check_prerequisites
            clean_build
            ;;
        test)
            check_prerequisites
            run_tests
            ;;
        lint)
            check_prerequisites
            run_lint
            ;;
        install)
            check_prerequisites
            install_debug
            ;;
        help|--help|-h)
            show_help
            ;;
        *)
            print_error "Unknown option: $1"
            echo "Run './build.sh help' for available options"
            exit 1
            ;;
    esac
    
    echo ""
    print_success "Build script completed successfully"
}

# Run main function
main "$@"
