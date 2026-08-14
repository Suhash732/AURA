with open("android/app/build.gradle.kts", "a") as f:
    f.write('\n    // Firebase\n    implementation(platform("com.google.firebase:firebase-bom:33.1.2"))\n    implementation("com.google.firebase:firebase-messaging")\n')
print("Updated gradle")
