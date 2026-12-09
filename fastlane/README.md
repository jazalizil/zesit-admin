fastlane documentation
----

# Installation

Make sure you have the latest version of the Xcode command line tools installed:

```sh
xcode-select --install
```

For _fastlane_ installation instructions, see [Installing _fastlane_](https://docs.fastlane.tools/#installing-fastlane)

# Available Actions

### macos_check_env

```sh
[bundle exec] fastlane macos_check_env
```

Vérifie l'environnement de release (secrets, clé ASC, chemins) sans rien builder

### macos_build

```sh
[bundle exec] fastlane macos_build
```



### macos_notarize

```sh
[bundle exec] fastlane macos_notarize
```



### macos_notes

```sh
[bundle exec] fastlane macos_notes
```

Génère les notes de release (forme de la v1.0.0 + commits git depuis le dernier tag)

### macos_publish

```sh
[bundle exec] fastlane macos_publish
```



### macos_release

```sh
[bundle exec] fastlane macos_release
```



----

This README.md is auto-generated and will be re-generated every time [_fastlane_](https://fastlane.tools) is run.

More information about _fastlane_ can be found on [fastlane.tools](https://fastlane.tools).

The documentation of _fastlane_ can be found on [docs.fastlane.tools](https://docs.fastlane.tools).
