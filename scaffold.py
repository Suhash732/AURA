import os
import urllib.request
import zipfile
import subprocess

root_dir = r"C:\Users\SUHASH\.gemini\antigravity\scratch"
os.chdir(root_dir)

# 1. Root files
with open(".gitignore", "w") as f:
    f.write("""# OS
.DS_Store
Thumbs.db

# IDEs
.idea/
.vscode/
*.iml
*.swp

# Python
__pycache__/
*.py[cod]
*$py.class
.venv/
venv/
env/
.env

# Android / Gradle
.gradle/
build/
app/build/
local.properties
.cxx/
captures/
*.apk
*.aab
*.keystore
!debug.keystore

# Logs
*.log
""")

with open("README.md", "w") as f:
    f.write("""# AURA AI

AURA AI is an Android-first, hybrid offline/online personal AI voice assistant and companion.

## Project Vision
AURA operates strictly under an UNDERSTAND -> AUTHORIZE -> EXECUTE -> VERIFY -> REPORT lifecycle, 
ensuring the user's intent is carried out precisely while maintaining strong privacy and security.

## Major Systems (Planned)
1. Voice & Conversation System
2. Personal Memory System
3. Context Engine
4. AI Orchestrator
5. Android Action System
6. Intelligent Event Automation
7. Tasks & Reminder System
8. Goals & Planning System
9. AI Companion System
10. Supported App Integration
11. Smart Notification System
12. Privacy & Permission System

## Technology Stack
- **Android Client**: Kotlin, Jetpack Compose, Android Architecture Components, Room, Coroutines/Flow.
- **Backend API**: Python 3.12, FastAPI, Pydantic, SQLAlchemy.
- **Database**: PostgreSQL (Server), Room/SQLite (Android Local).
- **AI Abstraction**: Provider-Agnostic Adapter Pattern.

## Project Structure
- `android/`: Native Android application.
- `backend/`: Python FastAPI backend.
- `docs/`: Architecture and development documentation.
- `scripts/`: Utility scripts.
- `tests/`: End-to-End tests and integration tests.

## Development & Security Philosophy
- **Modular and Testable**: Clear separation of concerns (Clean Architecture on Android, Routers/Services on backend).
- **Security**: No secrets checked into source control. API keys and sensitive tokens are strictly managed.
- **Privacy**: Granular permissions, local-first processing where practical, and explicit consent for external integrations.

**Current Development Stage:** FOUNDATION (Stage 3). No AI, Voice, or major features are implemented yet.
""")

with open(".env.example", "w") as f:
    f.write("""AI_PROVIDER_API_KEY=your_api_key_here
DATABASE_URL=postgresql://user:password@localhost:5432/aura_db
SECRET_KEY=replace_this_with_a_secure_random_key
""")

# 2. Docs
os.makedirs("docs", exist_ok=True)
with open("docs/ARCHITECTURE.md", "w") as f:
    f.write("# Architecture\nSee AURA V1.0 Architecture Design.\n")
with open("docs/TECH_STACK.md", "w") as f:
    f.write("# Technology Stack\n- Android: Kotlin, Compose, Room\n- Backend: Python, FastAPI, PostgreSQL\n")
with open("docs/DEVELOPMENT.md", "w") as f:
    f.write("# Development Guide\nGuidelines for developing AURA AI.\n")
with open("docs/ROADMAP.md", "w") as f:
    f.write("""# Development Roadmap
1. Foundation
2. Android foundation
3. Backend foundation
4. AI provider abstraction
5. AI orchestrator
6. Tool system
7. Voice system
8. Context engine
9. Memory system
10. Tasks
11. Goals
12. Android action system
13. Automation engine
14. Notifications
15. Companion system
16. Supported integrations
17. Privacy/security hardening
18. Testing
19. Optimization
20. Release preparation
""")

# 3. Scripts & Tests
os.makedirs("scripts", exist_ok=True)
os.makedirs("tests", exist_ok=True)

# 4. Backend
os.makedirs("backend", exist_ok=True)
os.chdir("backend")

with open("requirements.txt", "w") as f:
    f.write("""fastapi>=0.110.0
uvicorn>=0.29.0
pydantic>=2.6.4
""")

with open("README.md", "w") as f:
    f.write("# AURA Backend Foundation\nFastAPI backend for AURA AI.\n")

os.makedirs("app", exist_ok=True)
os.makedirs("app/api", exist_ok=True)
os.makedirs("app/core", exist_ok=True)
os.makedirs("app/schemas", exist_ok=True)
os.makedirs("app/services", exist_ok=True)
os.makedirs("app/repositories", exist_ok=True)
os.makedirs("app/orchestrator", exist_ok=True)
os.makedirs("app/tools", exist_ok=True)
os.makedirs("tests", exist_ok=True)

for dir_path in ["app", "app/api", "app/core", "app/schemas", "app/services", "app/repositories", "app/orchestrator", "app/tools", "tests"]:
    with open(f"{dir_path}/__init__.py", "w") as f:
        pass

with open("app/main.py", "w") as f:
    f.write("""from fastapi import FastAPI
from pydantic import BaseModel

app = FastAPI(title="AURA AI Backend", version="1.0.0")

class HealthResponse(BaseModel):
    status: str
    message: str

@app.get("/health", response_model=HealthResponse)
def health_check():
    return HealthResponse(status="ok", message="AURA AI backend is running (Foundation).")
""")

os.chdir(root_dir)

# 5. Android
os.makedirs("android", exist_ok=True)
os.chdir("android")

with open("settings.gradle.kts", "w") as f:
    f.write("""pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}
rootProject.name = "AURA"
include(":app")
""")

with open("build.gradle.kts", "w") as f:
    f.write("""// Top-level build file where you can add configuration options common to all sub-projects/modules.
plugins {
    id("com.android.application") version "8.5.2" apply false
    id("org.jetbrains.kotlin.android") version "2.0.0" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.0.0" apply false
}
""")

with open("gradle.properties", "w") as f:
    f.write("""org.gradle.jvmargs=-Xmx2048m -Dfile.encoding=UTF-8
android.useAndroidX=true
kotlin.code.style=official
android.nonTransitiveRClass=true
""")

os.makedirs("app/src/main/java/com/aura/ai", exist_ok=True)
os.makedirs("app/src/main/res/values", exist_ok=True)
os.makedirs("app/src/main/res/drawable", exist_ok=True)
os.makedirs("app/src/test/java/com/aura/ai", exist_ok=True)
os.makedirs("app/src/androidTest/java/com/aura/ai", exist_ok=True)

for pkg in ["presentation", "domain", "data", "core", "voice", "conversation", "memory", "context", "orchestrator", "actions", "automation", "tasks", "goals", "companion", "integrations", "notifications", "privacy"]:
    os.makedirs(f"app/src/main/java/com/aura/ai/{pkg}", exist_ok=True)

with open("app/build.gradle.kts", "w") as f:
    f.write("""plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.aura.ai"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.aura.ai"
        minSdk = 26
        targetSdk = 34
        versionCode = 1
        versionName = "1.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables {
            useSupportLibrary = true
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    buildFeatures {
        compose = true
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.4")
    implementation("androidx.activity:activity-compose:1.9.1")
    implementation(platform("androidx.compose:compose-bom:2024.06.00"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    testImplementation("junit:junit:4.13.2")
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.6.1")
    androidTestImplementation(platform("androidx.compose:compose-bom:2024.06.00"))
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
    debugImplementation("androidx.compose.ui:ui-tooling")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}
""")

with open("app/src/main/AndroidManifest.xml", "w") as f:
    f.write("""<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:tools="http://schemas.android.com/tools">

    <application
        android:allowBackup="true"
        android:dataExtractionRules="@xml/data_extraction_rules"
        android:fullBackupContent="@xml/backup_rules"
        android:icon="@mipmap/ic_launcher"
        android:label="@string/app_name"
        android:roundIcon="@mipmap/ic_launcher_round"
        android:supportsRtl="true"
        android:theme="@style/Theme.AURA"
        tools:targetApi="31">
        <activity
            android:name=".MainActivity"
            android:exported="true"
            android:theme="@style/Theme.AURA">
            <intent-filter>
                <action android:name="android.intent.action.MAIN" />
                <category android:name="android.intent.category.LAUNCHER" />
            </intent-filter>
        </activity>
    </application>
</manifest>
""")

os.makedirs("app/src/main/res/xml", exist_ok=True)
with open("app/src/main/res/xml/backup_rules.xml", "w") as f:
    f.write("""<?xml version="1.0" encoding="utf-8"?><full-backup-content><include domain="sharedpref" path="."/><exclude domain="sharedpref" path="device.xml"/></full-backup-content>""")
with open("app/src/main/res/xml/data_extraction_rules.xml", "w") as f:
    f.write("""<?xml version="1.0" encoding="utf-8"?><data-extraction-rules><cloud-network><exclude domain="sharedpref" path="device.xml"/></cloud-network></data-extraction-rules>""")

with open("app/src/main/res/values/strings.xml", "w") as f:
    f.write("""<resources>
    <string name="app_name">AURA</string>
</resources>
""")

with open("app/src/main/res/values/themes.xml", "w") as f:
    f.write("""<resources>
    <style name="Theme.AURA" parent="android:Theme.Material.Light.NoActionBar" />
</resources>
""")

with open("app/src/main/java/com/aura/ai/MainActivity.kt", "w") as f:
    f.write("""package com.aura.ai

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    Greeting("AURA AI Foundation")
                }
            }
        }
    }
}

@Composable
fun Greeting(name: String, modifier: Modifier = Modifier) {
    Text(
        text = "Welcome to $name!",
        modifier = modifier
    )
}
""")

print("Project foundation files created.")
