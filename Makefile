# Shortcuts for building and checking the app.
# Locally every command runs inside Docker. On CI (no Docker wrapper) use: make <target> RUN=
# App parameters (APP_NAME, APP_ID, APP_URL, APP_VERSION_NAME, APP_VERSION_CODE) are read from the
# environment, so:  APP_URL=https://example.com make debug

RUN    ?= docker compose run --rm dev
GRADLE  = $(RUN) ./gradlew

# Debug APKs are copied to $(DIST)/<app-name>-<edition>-<version>-<YYYYMMDDHHmm>.apk (name from APP_NAME, then app.properties).
ifndef STAMP
STAMP := $(shell date +%Y%m%d%H%M)
endif
DIST        ?= dist
# Dev builds: versionName is <version>-<stamp> (stamp: YYYYMMDDHHmm). The version is APP_VERSION_NAME (environment,
# then app.properties, then the latest CHANGELOG.md release).
# versionCode is the yyMMddHH part of the stamp, because the full stamp does not fit Android's 32-bit versionCode. Release builds are not affected.
H           := \#
DEV_BASE     = $(or $(APP_VERSION_NAME),$(call prop,APP_VERSION_NAME),$(shell sed -n 's/^$(H)$(H) \[\([0-9][^]]*\)\].*/\1/p' CHANGELOG.md | head -n1),0.1.0)
DEV_NAME     = $(DEV_BASE)-$(STAMP)
DEV_CODE     = $(shell printf '%s' '$(STAMP)' | cut -c3-10)
DEV_VERSION  = -PAPP_VERSION_CODE=$(DEV_CODE) -PAPP_VERSION_NAME="$(DEV_NAME)"
prop  = $(shell sed -n 's/^$(1)=//p' app.properties)
slug  = $(shell printf '%s' '$(1)' | sed 's/[^A-Za-z0-9]\+/-/g; s/^-//; s/-$$//' | tr 'A-Z' 'a-z')
app_name = $(or $(APP_NAME),$(call prop,APP_NAME),Critters)
# $(1) = edition (lowercase, as in the Gradle output path), $(2) = edition label used in the file name
apk = $(DIST)/$(call slug,$(app_name) $(2))-$(DEV_NAME).apk
copy_apk = mkdir -p $(DIST) && cp app/build/outputs/apk/$(1)/debug/app-$(1)-debug.apk "$(apk)" && echo "-> $(apk)"

.DEFAULT_GOAL := help
.PHONY: help image check test lint dev dev-classic dev-life debug debug-classic debug-life install install-classic install-life release adb-devices clean shell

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

dev: dev-classic dev-life ## Build both debug APKs into dist/ as <app>-<edition>-<version>-<YYYYMMDDHHmm>.apk

dev-classic: ## Build the Classic debug APK into dist/
	$(GRADLE) $(DEV_VERSION) assembleClassicDebug
	$(call copy_apk,classic,Classic)

dev-life: ## Build the Life debug APK into dist/
	$(GRADLE) $(DEV_VERSION) assembleLifeDebug
	$(call copy_apk,life,Life)

debug: dev ## Alias of dev
debug-classic: dev-classic ## Alias of dev-classic
debug-life: dev-life ## Alias of dev-life

install: install-classic install-life ## Install both editions on a device/emulator (they sit side by side)

install-classic: ## Build and install the Classic edition
	$(GRADLE) $(DEV_VERSION) installClassicDebug

install-life: ## Build and install the Life edition
	$(GRADLE) $(DEV_VERSION) installLifeDebug

release: ## Build signed release APKs and AABs for both editions (needs signing, see README)
	$(GRADLE) assembleClassicRelease assembleLifeRelease bundleClassicRelease bundleLifeRelease

adb-devices: ## List devices seen by adb inside the container
	$(RUN) adb devices

clean: ## Remove build outputs (and the APKs in dist/)
	$(GRADLE) clean
	rm -f $(DIST)/*.apk

shell: ## Open a shell in the dev container
	$(RUN) bash
