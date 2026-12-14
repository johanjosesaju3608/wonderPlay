# wonderPlay 1.2.0 Implementation Plan

> Implement inline using superpowers:executing-plans.

**Goal:** Ship the approved Hume-inspired design, lively motion and correct search radio.
**Architecture:** Retain Compose, Room and Media3. Restyle shared components and primary screen compositions; route search selection through an explicit single-track entry point.
**Tech Stack:** Kotlin, Compose Material3, Media3, Room.
**Spec:** docs/superpowers/specs/2026-12-14-hume-design.md

## Global constraints
Preserve com.wonderplay, signing certificate, DB schemas, preference keys and download paths. Version 1.2.0/code10. Honour reduced motion, light theme, large fonts and system insets.

## Review focus
Search queue must omit unrelated results; explicit collections must retain order; animation must not break player layout constraints; floating controls must not hide final list rows; upgrade must preserve existing data.

- [x] Add real search-row tap regression coverage, observe failure, implement single-track search entry point and rerun tests.
- [x] Restyle DesignSystem, Components and Home/Search/Library composition with rounded layered panels and actionable overview cards.
- [x] Add shared spring press/entrance transitions and update floating navigation/player/settings/details/lyrics styling. Verify reduced motion and player bounds.
- [x] Build, unit test and lint; review diff; inspect primary screens on Android when possible.
- [x] Bump version; sign release with existing key; verify certificate and in-place 1.1.1 update with seeded library data.
- [ ] Publish source and signed APK, checksums and concise release notes.
