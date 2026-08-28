# StatsWrap dev Makefile
# Common shortcuts for the Gradle wrapper. Each target is a thin wrapper so
# CI and local builds stay aligned.

GRADLE := ./gradlew
APP_ID := com.statswrap

.PHONY: help build install test lint clean run release release-bundle

help:
	@echo "StatsWrap dev targets:"
	@echo "  make build         - assemble debug APK"
	@echo "  make install       - install debug APK on connected device"
	@echo "  make test          - run unit tests"
	@echo "  make lint          - run Android lint"
	@echo "  make clean         - remove all build outputs"
	@echo "  make run           - install + launch the app"
	@echo "  make release       - assemble release APK (R8 minified)"
	@echo "  make release-bundle- build a signed AAB for Play Store"

build:
	$(GRADLE) assembleDebug

install:
	$(GRADLE) installDebug

test:
	$(GRADLE) testDebugUnitTest

lint:
	$(GRADLE) lintDebug

clean:
	$(GRADLE) clean

run: install
	adb shell am start -n $(APP_ID)/.MainActivity

release:
	$(GRADLE) assembleRelease

release-bundle:
	$(GRADLE) bundleRelease
