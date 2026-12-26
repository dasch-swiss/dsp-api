---
title: "A type error in a spec that extends E2EZSpec makes the Scala compiler hang"
date: 2026-12-26
category: build-errors
component: test-it
module: modules/testkit/src/main/scala/org/knora/webapi/E2EZSpec.scala
problem_type: build-error
severity: medium
symptoms:
  - "`bazel build //modules/test-it:test` runs for many minutes with one worker at 100 % CPU and prints no error"
  - "A thread dump of the worker shows only `dotty.tools.dotc.core.TypeComparer`"
root_cause: "`E2EZSpec.Environment` is an intersection of dozens of services. With a type error in a test body, the compiler keeps comparing types with it and does not get to report the error."
tags: [scala, compiler, zio-test, bazel, test-it, test-e2e]
issue: "DEV-8837"
---

# A type error in a spec that extends E2EZSpec makes the Scala compiler hang

## Problem

After a change in the main code, `//modules/test-it:test` did not finish compiling: more than ten minutes, no message. The
cause was a single call with a wrong argument type, `checkIriExists(iri: SmartIri)`, in one of about 70 files.
Without errors the same target compiles in one to two minutes.

## Root Cause

The environment of `E2EZSpec` is an intersection of dozens of services. That the size of this type is the reason was
concluded from the solution below, not from the compiler's code.

## Solution

Compile the specs against a stub with a small environment. All errors then appear within about 20 seconds:

1. Stop the hanging build and its worker. `bazel shutdown` waits for the running client.
2. Copy `modules/test-it/src/test/scala/org` to a temporary package, for example `modules/test-it/scratch`, with a
   `scala_junit_test` that has the dependencies of `//modules/test-it:test`.
3. Add `abstract class Stub extends ZIOSpecDefault` with the members of `E2EZSpec` that specs use, `type env = Nothing`
   and `def e2eSpec: Spec[Nothing, Any]`. In the copy, replace `extends E2EZSpec` with `extends Stub`.
4. Build it, fix the errors in the original files, and delete the package.

`Nothing` as the environment accepts every spec, so a service that is missing in `E2EZSpec.Environment` is not reported.

## Prevention

- If `test-it` or `test-e2e` compiles for more than three minutes, assume a type error and do not wait.
- After changing a signature in the main code, search `modules/test-it` and `modules/test-e2e` for its callers first.
