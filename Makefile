.PHONY: build install test lint clean run

build:
	./gradlew assembleDebug

install:
	./gradlew installDebug

test:
	./gradlew testDebugUnitTest

lint:
	./gradlew lintDebug

clean:
	./gradlew clean

run: install
	adb shell am start -n com.statswrap/.MainActivity
