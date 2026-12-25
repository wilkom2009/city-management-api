#!/usr/bin/env bash

set -euo pipefail

# ============================================================
# Spec Kit - Enterprise Engineering Setup
# ============================================================

readonly PRESET_ID="java-enterprise"
readonly PRESET_VERSION="0.1.0"

readonly EXTENSION_ID="enterprise-audit"
readonly EXTENSION_VERSION="0.1.0"

readonly GITHUB_BASE_URL="https://github.com/wilkom2009"

readonly PRESET_URL="${GITHUB_BASE_URL}/speckit-preset-java-enterprise/archive/refs/tags/v${PRESET_VERSION}.zip"
readonly EXTENSION_URL="${GITHUB_BASE_URL}/speckit-extension-enterprise-audit/archive/refs/tags/v${EXTENSION_VERSION}.zip"

readonly PROJECT_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"

cd "$PROJECT_ROOT"

# ------------------------------------------------------------
# Logging
# ------------------------------------------------------------

info() {
    printf '[INFO] %s\n' "$1"
}

success() {
    printf '[OK] %s\n' "$1"
}

fail() {
    printf '[ERROR] %s\n' "$1" >&2
    exit 1
}

# ------------------------------------------------------------
# Prerequisites
# ------------------------------------------------------------

check_prerequisites() {
    info "Checking prerequisites..."

    [[ -d ".specify" ]] ||
        fail "Spec Kit project not found."

    command -v specify >/dev/null 2>&1 ||
        fail "Spec Kit CLI is required."

    command -v python3 >/dev/null 2>&1 ||
        fail "Python 3 is required."

    local cli_version
    cli_version="$(specify --version)"

    python3 - "$cli_version" <<'PY' ||
import re
import sys

match = re.search(r"\b(\d+)\.(\d+)\.(\d+)\b", sys.argv[1])

if not match:
    sys.exit(1)

version = tuple(map(int, match.groups()))
sys.exit(0 if (1, 4, 0) <= version < (2, 0, 0) else 1)
PY
        fail "Expected Spec Kit CLI >= 1.4.0 and < 2.0.0."

    success "$cli_version"
    success "$(python3 --version)"
}

# ------------------------------------------------------------
# Python environment
# ------------------------------------------------------------

configure_python() {
    info "Checking PyYAML availability..."

    local interpreter="${SPECKIT_PYTHON_EXECUTABLE:-python3}"

    if ! "$interpreter" -c "import yaml" >/dev/null 2>&1; then

        [[ -z "${SPECKIT_PYTHON_EXECUTABLE:-}" ]] ||
            fail "Configured Python interpreter cannot import PyYAML."

        command -v uv >/dev/null 2>&1 ||
            fail "PyYAML is required for template composition."

        interpreter="$(uv tool dir)/specify-cli/bin/python"

        [[ -x "$interpreter" ]] ||
            fail "Spec Kit Python interpreter not found."

        "$interpreter" -c "import yaml" >/dev/null 2>&1 ||
            fail "PyYAML is unavailable in the Spec Kit environment."
    fi

    export SPECKIT_PYTHON_EXECUTABLE="$interpreter"

    success "Python interpreter: $interpreter"
    success "PyYAML $("$interpreter" -c 'import yaml; print(yaml.__version__)')"
}

# ------------------------------------------------------------
# Installed component inspection
# ------------------------------------------------------------

get_installed_version() {
    local registry="$1"
    local category="$2"
    local component="$3"

    python3 - "$registry" "$category" "$component" <<'PY'
import json
import sys
from pathlib import Path

registry = Path(sys.argv[1])
category = sys.argv[2]
component = sys.argv[3]

if not registry.exists():
    sys.exit(0)

with registry.open(encoding="utf-8") as file:
    data = json.load(file)

entry = data[category].get(component)

if entry is not None:
    if entry.get("enabled") is not True:
        sys.exit(f"{component} is installed but disabled.")

    version = entry.get("version")

    if not version:
        sys.exit(f"Missing version for {component}.")

    print(version)
PY
}

# ------------------------------------------------------------
# Component installation
# ------------------------------------------------------------

install_preset() {
    local installed_version

    installed_version="$(get_installed_version \
        ".specify/presets/.registry" \
        "presets" \
        "$PRESET_ID")"

    if [[ "$installed_version" == "$PRESET_VERSION" ]]; then
        success "$PRESET_ID v$PRESET_VERSION already installed."
        return
    fi

    [[ -z "$installed_version" ]] ||
        fail "$PRESET_ID v$installed_version installed. Expected v$PRESET_VERSION."

    info "Installing $PRESET_ID v$PRESET_VERSION..."

    specify preset add --from "$PRESET_URL"
}

install_extension() {
    local installed_version

    installed_version="$(get_installed_version \
        ".specify/extensions/.registry" \
        "extensions" \
        "$EXTENSION_ID")"

    if [[ "$installed_version" == "$EXTENSION_VERSION" ]]; then
        success "$EXTENSION_ID v$EXTENSION_VERSION already installed."
        return
    fi

    [[ -z "$installed_version" ]] ||
        fail "$EXTENSION_ID v$installed_version installed. Expected v$EXTENSION_VERSION."

    info "Installing $EXTENSION_ID v$EXTENSION_VERSION..."

    specify extension add "$EXTENSION_ID" \
        --from "$EXTENSION_URL"
}

# ------------------------------------------------------------
# Installation verification
# ------------------------------------------------------------

verify_installation() {
    info "Verifying installation..."

    local preset_version
    local extension_version

    preset_version="$(get_installed_version \
        ".specify/presets/.registry" \
        "presets" \
        "$PRESET_ID")"

    extension_version="$(get_installed_version \
        ".specify/extensions/.registry" \
        "extensions" \
        "$EXTENSION_ID")"

    [[ "$preset_version" == "$PRESET_VERSION" ]] ||
        fail "Preset verification failed."

    [[ "$extension_version" == "$EXTENSION_VERSION" ]] ||
        fail "Extension verification failed."

    grep -Fq "source: preset:java-enterprise" \
        ".github/skills/speckit-tasks/SKILL.md" ||
        fail "Enterprise tasks skill is missing or invalid."

    grep -Fq "source: extension:enterprise-audit" \
        ".github/skills/speckit-enterprise-audit-check/SKILL.md" ||
        fail "Enterprise audit skill is missing or invalid."

    [[ -f ".specify/extensions/enterprise-audit/scripts/validate_artifacts.py" ]] ||
        fail "Enterprise audit validator is missing."

    local template

    for template in spec-template plan-template tasks-template; do
        [[ -f ".specify/presets/java-enterprise/templates/${template}.md" ]] ||
            fail "Missing template: $template"
    done

    success "Enterprise preset verified."
    success "Enterprise audit extension verified."
    success "Copilot skills verified."
}

# ------------------------------------------------------------
# Main
# ------------------------------------------------------------

main() {
    info "Starting Spec Kit enterprise setup..."

    check_prerequisites
    configure_python
    install_preset
    install_extension
    verify_installation

    success "Spec Kit enterprise setup completed successfully."

    info "Ensure your AI agent environment can access PyYAML."
}

main "$@"