# Feature: Served Web Browser Tests

## Operator Notes

<!-- Human operator writes here. Agents MUST read and respect before making any changes. Agents MUST NOT modify this section. -->

## Overview

This JVM module runs Playwright tests against the served Web application using isolated synthetic data. The admin user editor journeys cover create and edit, responsive actions, confirmation, pending saves and retry at compact and desktop widths.

## Routes

The tests exercise application routes through the running server. This module exposes no routes.

## Models

The browser fixture creates an isolated browser context for each journey. Tests interact with the rendered pages using Playwright locators.

## Architecture Notes

The module uses Playwright and JUnit. Run `./gradlew browserTest` from the repository root. See the [served Web browser verification guide](../README.md#served-web-browser-verification) for prerequisites, isolation, artifacts and limitations.
