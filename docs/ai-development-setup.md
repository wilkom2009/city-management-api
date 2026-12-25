# AI-Assisted Development Setup

City Management API uses GitHub Spec Kit and GitHub Copilot
to standardize specification-driven development, engineering
reviews, requirements traceability and Test-Driven Development.

## 1. Prerequisites

- Git and Bash
- Spec Kit CLI >= 1.4.0 and < 2.0.0
- Python 3 with PyYAML
- GitHub Copilot with agent skills support
- uv (optional)

Validated on macOS with Spec Kit 1.4.0 and GitHub Copilot Skills.

## 2. Installation

From the repository root:

```bash
./scripts/setup-speckit.sh
```

The script checks prerequisites, installs missing components
and verifies generated Copilot skills.

It can be executed multiple times without reinstalling
matching versions. Version conflicts require manual resolution.

Review external source URLs before confirming installation.

### Installed Components

| Component                                                                                     | Version | Purpose                                                |
| --------------------------------------------------------------------------------------------- | ------- | ------------------------------------------------------ |
| [Java Enterprise Preset](https://github.com/wilkom2009/speckit-preset-java-enterprise)        | v0.1.0  | Specification conventions, engineering reviews and TDD |
| [Enterprise Artifact Audit](https://github.com/wilkom2009/speckit-extension-enterprise-audit) | v0.1.0  | Structural compliance checks                           |

## 3. Python Environment

Template composition requires PyYAML.

For uv-based installations, if PyYAML is unavailable
in the default Python environment:

```bash
export SPECKIT_PYTHON_EXECUTABLE="$(uv tool dir)/specify-cli/bin/python"
```

Verify the interpreter:

```bash
"$SPECKIT_PYTHON_EXECUTABLE" -c "import yaml; print(yaml.__version__)"
```

Ensure Copilot's execution environment receives this variable.
The setup script does not persist environment changes.

## 4. Verification and Usage

Verify installed components:

```bash
specify preset list
specify extension list
```

Both enterprise components should be enabled.

Use the standard GitHub Copilot workflow:

```text
/speckit-specify
/speckit-plan
/speckit-tasks
```

Run structural compliance checks on a feature directory:

```text
/speckit-enterprise-audit-check specs/003-paginated-municipality-listing
```

Existing features created before preset adoption may
report compliance violations.

## 5. Maintenance and Governance

- Component versions are pinned in `scripts/setup-speckit.sh`.
- Installed dependencies and their generated skills are
  excluded from Git.
- Update dependencies through the setup script and validate
  compatibility before adoption.
- Avoid manually editing generated files.
- Structural checks do not replace functional validation,
  automated tests or human review.
- All changes remain subject to the project constitution
  and [AGENTS.md](../AGENTS.md).

For component-specific configuration and limitations,
refer to the respective repositories.

[Back to project README](../README.md)
