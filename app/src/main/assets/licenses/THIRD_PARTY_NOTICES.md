# Third-party notices

WeekStep source is MIT-licensed under LICENSE. Dependency and reference licenses remain separate.

## Protocol reference

pitpat-treadmill-control, https://github.com/azmke/pitpat-treadmill-control, MIT, Copyright (c) 2025 Alexander. The locally supplied `treadmill_data.py`, `bluetooth_manager.py` and `treadmill_controller.py` informed telemetry offsets, checksum, control payload fields and notification-driven write-slot behavior. WeekStep uses an independently written Kotlin implementation. No GPL source was imported. Full reference license:

MIT License

Copyright (c) 2025 Alexander

Permission is hereby granted, free of charge, to any person obtaining a copy
of this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights
to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
copies of the Software, and to permit persons to whom the Software is
furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in all
copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
SOFTWARE.

## Android dependencies

AndroidX Compose, Activity, Lifecycle, Room, DataStore, Glance, WorkManager and AndroidX Test: Apache-2.0 (Android Open Source Project). Kotlin standard library and kotlinx.coroutines: Apache-2.0 (JetBrains). JUnit 4 is test-only, Eclipse Public License 1.0. Android Gradle Plugin and Gradle are build tools, Apache-2.0.

The release runtime graph below lists Maven coordinates resolved for 1.2.0. AndroidX, Kotlin, coroutines, JetBrains annotations, Okio, JSpecify and Guava ListenableFuture use Apache 2.0. AndroidX external protobuf artifacts use BSD-3-Clause. See [Apache 2.0](app/src/main/assets/licenses/Apache-2.0.txt) and [protobuf](app/src/main/assets/licenses/protobuf.txt). License texts and these notices are bundled under assets/licenses in the APK.

### Release runtime dependencies

- `androidx.activity:activity:1.10.1`
- `androidx.activity:activity-compose:1.10.1`
- `androidx.activity:activity-ktx:1.10.1`
- `androidx.annotation:annotation:1.9.1`
- `androidx.annotation:annotation-experimental:1.4.1`
- `androidx.annotation:annotation-jvm:1.9.1`
- `androidx.arch.core:core-common:2.2.0`
- `androidx.arch.core:core-runtime:2.2.0`
- `androidx.autofill:autofill:1.0.0`
- `androidx.collection:collection:1.5.0`
- `androidx.collection:collection-jvm:1.5.0`
- `androidx.collection:collection-ktx:1.5.0`
- `androidx.compose:compose-bom:2025.04.01`
- `androidx.compose.animation:animation:1.8.0`
- `androidx.compose.animation:animation-android:1.8.0`
- `androidx.compose.animation:animation-core:1.8.0`
- `androidx.compose.animation:animation-core-android:1.8.0`
- `androidx.compose.foundation:foundation:1.8.0`
- `androidx.compose.foundation:foundation-android:1.8.0`
- `androidx.compose.foundation:foundation-layout:1.8.0`
- `androidx.compose.foundation:foundation-layout-android:1.8.0`
- `androidx.compose.material:material-icons-core:1.7.8`
- `androidx.compose.material:material-icons-core-android:1.7.8`
- `androidx.compose.material:material-icons-extended:1.7.8`
- `androidx.compose.material:material-icons-extended-android:1.7.8`
- `androidx.compose.material:material-ripple:1.8.0`
- `androidx.compose.material:material-ripple-android:1.8.0`
- `androidx.compose.material3:material3:1.3.2`
- `androidx.compose.material3:material3-android:1.3.2`
- `androidx.compose.runtime:runtime:1.8.0`
- `androidx.compose.runtime:runtime-android:1.8.0`
- `androidx.compose.runtime:runtime-saveable:1.8.0`
- `androidx.compose.runtime:runtime-saveable-android:1.8.0`
- `androidx.compose.ui:ui:1.8.0`
- `androidx.compose.ui:ui-android:1.8.0`
- `androidx.compose.ui:ui-geometry:1.8.0`
- `androidx.compose.ui:ui-geometry-android:1.8.0`
- `androidx.compose.ui:ui-graphics:1.8.0`
- `androidx.compose.ui:ui-graphics-android:1.8.0`
- `androidx.compose.ui:ui-text:1.8.0`
- `androidx.compose.ui:ui-text-android:1.8.0`
- `androidx.compose.ui:ui-tooling-preview:1.8.0`
- `androidx.compose.ui:ui-tooling-preview-android:1.8.0`
- `androidx.compose.ui:ui-unit:1.8.0`
- `androidx.compose.ui:ui-unit-android:1.8.0`
- `androidx.compose.ui:ui-util:1.8.0`
- `androidx.compose.ui:ui-util-android:1.8.0`
- `androidx.concurrent:concurrent-futures:1.1.0`
- `androidx.concurrent:concurrent-futures-ktx:1.1.0`
- `androidx.core:core:1.13.1`
- `androidx.core:core-ktx:1.13.1`
- `androidx.core:core-remoteviews:1.1.0`
- `androidx.core:core-viewtree:1.0.0`
- `androidx.customview:customview-poolingcontainer:1.0.0`
- `androidx.datastore:datastore:1.1.4`
- `androidx.datastore:datastore-android:1.1.4`
- `androidx.datastore:datastore-core:1.1.4`
- `androidx.datastore:datastore-core-android:1.1.4`
- `androidx.datastore:datastore-core-okio:1.1.4`
- `androidx.datastore:datastore-core-okio-jvm:1.1.4`
- `androidx.datastore:datastore-preferences:1.1.4`
- `androidx.datastore:datastore-preferences-android:1.1.4`
- `androidx.datastore:datastore-preferences-core:1.1.4`
- `androidx.datastore:datastore-preferences-core-jvm:1.1.4`
- `androidx.datastore:datastore-preferences-external-protobuf:1.1.4`
- `androidx.datastore:datastore-preferences-proto:1.1.4`
- `androidx.emoji2:emoji2:1.4.0`
- `androidx.glance:glance:1.1.1`
- `androidx.glance:glance-appwidget:1.1.1`
- `androidx.glance:glance-appwidget-external-protobuf:1.1.1`
- `androidx.glance:glance-appwidget-proto:1.1.1`
- `androidx.graphics:graphics-path:1.0.1`
- `androidx.interpolator:interpolator:1.0.0`
- `androidx.lifecycle:lifecycle-common:2.8.7`
- `androidx.lifecycle:lifecycle-common-java8:2.8.7`
- `androidx.lifecycle:lifecycle-common-jvm:2.8.7`
- `androidx.lifecycle:lifecycle-livedata:2.8.7`
- `androidx.lifecycle:lifecycle-livedata-core:2.8.7`
- `androidx.lifecycle:lifecycle-livedata-core-ktx:2.8.7`
- `androidx.lifecycle:lifecycle-process:2.8.7`
- `androidx.lifecycle:lifecycle-runtime:2.8.7`
- `androidx.lifecycle:lifecycle-runtime-android:2.8.7`
- `androidx.lifecycle:lifecycle-runtime-compose:2.8.7`
- `androidx.lifecycle:lifecycle-runtime-compose-android:2.8.7`
- `androidx.lifecycle:lifecycle-runtime-ktx:2.8.7`
- `androidx.lifecycle:lifecycle-runtime-ktx-android:2.8.7`
- `androidx.lifecycle:lifecycle-service:2.8.7`
- `androidx.lifecycle:lifecycle-viewmodel:2.8.7`
- `androidx.lifecycle:lifecycle-viewmodel-android:2.8.7`
- `androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7`
- `androidx.lifecycle:lifecycle-viewmodel-compose-android:2.8.7`
- `androidx.lifecycle:lifecycle-viewmodel-ktx:2.8.7`
- `androidx.lifecycle:lifecycle-viewmodel-savedstate:2.8.7`
- `androidx.profileinstaller:profileinstaller:1.4.0`
- `androidx.room:room-common:2.7.1`
- `androidx.room:room-common-jvm:2.7.1`
- `androidx.room:room-ktx:2.7.1`
- `androidx.room:room-runtime:2.7.1`
- `androidx.room:room-runtime-android:2.7.1`
- `androidx.savedstate:savedstate:1.2.1`
- `androidx.savedstate:savedstate-ktx:1.2.1`
- `androidx.sqlite:sqlite:2.5.0`
- `androidx.sqlite:sqlite-android:2.5.0`
- `androidx.sqlite:sqlite-framework:2.5.0`
- `androidx.sqlite:sqlite-framework-android:2.5.0`
- `androidx.startup:startup-runtime:1.1.1`
- `androidx.tracing:tracing:1.2.0`
- `androidx.tracing:tracing-ktx:1.2.0`
- `androidx.versionedparcelable:versionedparcelable:1.1.1`
- `androidx.work:work-runtime:2.10.1`
- `androidx.work:work-runtime-ktx:2.10.1`
- `com.google.guava:listenablefuture:1.0`
- `com.squareup.okio:okio:3.4.0`
- `com.squareup.okio:okio-jvm:3.4.0`
- `org.jetbrains:annotations:23.0.0`
- `org.jetbrains.kotlin:kotlin-android-extensions-runtime:1.9.22`
- `org.jetbrains.kotlin:kotlin-parcelize-runtime:1.9.22`
- `org.jetbrains.kotlin:kotlin-stdlib:2.1.20`
- `org.jetbrains.kotlin:kotlin-stdlib-common:2.1.20`
- `org.jetbrains.kotlin:kotlin-stdlib-jdk7:1.8.20`
- `org.jetbrains.kotlin:kotlin-stdlib-jdk8:1.8.20`
- `org.jetbrains.kotlinx:kotlinx-coroutines-android:1.7.3`
- `org.jetbrains.kotlinx:kotlinx-coroutines-bom:1.7.3`
- `org.jetbrains.kotlinx:kotlinx-coroutines-core:1.7.3`
- `org.jetbrains.kotlinx:kotlinx-coroutines-core-jvm:1.7.3`
- `org.jspecify:jspecify:1.0.0`
