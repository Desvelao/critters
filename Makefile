# Shortcuts for building and checking the app.
# Locally every command runs inside Docker. On CI (no Docker wrapper) use: make <target> RUN=
# App parameters (APP_NAME, APP_ID, APP_URL, APP_VERSION_NAME, APP_VERSION_CODE) are read from the
# environment, so:  APP_URL=https://example.com make debug

RUN    ?= docker compose run --rm dev
GRADLE  = $(RUN) ./gradlew

# Debug APKs are copied to $(DIST)/<app-name>-<edition>-<date>.apk (name from APP_NAME, then app.properties).
STAMP ?= $(shell date +%Y%m%d-%H%M)
DIST  ?= dist
prop  = $(shell sed -n 's/^$(1)=//p' app.properties)
slug  = $(shell printf '%s' '$(1)' | sed 's/[^A-Za-z0-9]\+/-/g; s/^-//; s/-$$//' | tr 'A-Z' 'a-z')
app_name = $(or $(APP_NAME),$(call prop,APP_NAME),Critters)
# $(1) = edition (lowercase, as in the Gradle output path), $(2) = edition label used in the file name
copy_apk = mkdir -p $(DIST) && cp app/build/outputs/apk/$(1)/debug/app-$(1)-debug.apk "$(DIST)/$(call slug,$(app_name) $(2))-$(STAMP).apk"

.DEFAULT_GOAL := help
.PHONY: help image check test lint debug debug-classic debug-life install install-classic install-life release adb-devices clean shell

help: ## List the available targets
	@grep -E '^[a-zA-Z_-]+:.*## ' $(MAKEFILE_LIST) | awk -F':.*## ' '{printf "  %-12s %s\n", $$1, $$2}'

image: ## Build the Docker dev image (once, and after Dockerfile changes)
	docker compose build

# testDebugUnitTest (unqualified) runs in every library module that has it; :app has one task per edition.
TESTS = :core:sim:test :core:creatures:test testDebugUnitTest testClassicDebugUnitTest testLifeDebugUnitTest

check: ## Standard check: unit tests (every module, both editions) and lint
	$(GRADLE) $(TESTS) lint

test: ## Unit tests only
	$(GRADLE) $(TESTS)

lint: ## Android lint only
	$(GRADLE) lint

debug: ## Build both debug APKs into dist/ as <app>-<edition>-<date>.apk
	$(GRADLE) assembleClassicDebug assembleLifeDebug
	$(call copy_apk,classic,Classic)
	$(call copy_apk,life,Life)

debug-classic: ## Build the Classic debug APK into dist/
	$(GRADLE) assembleClassicDebug
	$(call copy_apk,classic,Classic)

debug-life: ## Build the Life debug APK into dist/
	$(GRADLE) assembleLifeDebug
	$(call copy_apk,life,Life)

install: install-classic install-life ## Install both editions on a device/emulator (they sit side by side)

install-classic: ## Build and install the Classic edition
	$(GRADLE) installClassicDebug

install-life: ## Build and install the Life edition
	$(GRADLE) installLifeDebug

release: ## Build signed release APKs and AABs for both editions (needs signing, see README)
	$(GRADLE) assembleClassicRelease assembleLifeRelease bundleClassicRelease bundleLifeRelease

adb-devices: ## List devices seen by adb inside the container
	$(RUN) adb devices

clean: ## Remove build outputs (and the APKs in dist/)
	$(GRADLE) clean
	rm -f $(DIST)/*.apk

shell: ## Open a shell in the dev container
	$(RUN) bash
