plugins {
	alias(libs.plugins.android.application)
	id("com.google.gms.google-services")
}

android {
	namespace = "com.unnebulous.consultapronta"
	compileSdk {
		version = release(37) {
			minorApiLevel = 1
		}
	}

	defaultConfig {
		applicationId = "com.unnebulous.consultapronta"
		minSdk = 24
		targetSdk = 36
		versionCode = 1
		versionName = "1.0"

		testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
	}

	buildTypes {
		release {
			isMinifyEnabled = false
			proguardFiles(
				getDefaultProguardFile("proguard-android-optimize.txt"),
				"proguard-rules.pro"
			)
		}
	}

	compileOptions {
		isCoreLibraryDesugaringEnabled = true
		sourceCompatibility = JavaVersion.VERSION_11
		targetCompatibility = JavaVersion.VERSION_11
	}

	buildFeatures {
		viewBinding = true
	}
}

configurations {
	all {
		exclude(group = "net.sf.kxml", module = "kxml2")
		exclude(group = "xmlpull", module = "xmlpull")
		exclude(group = "org.jetbrains", module = "annotations-java5")
	}
}

dependencies {
	implementation(libs.androidx.activity.ktx)
	implementation(libs.androidx.core.ktx)
	implementation(libs.androidx.appcompat)
	implementation(libs.material)
	implementation(libs.androidx.activity)
	implementation(libs.androidx.constraintlayout)
	implementation(platform(libs.firebase.bom))
	implementation(libs.firebase.auth)
	implementation(libs.firebase.firestore)
	implementation(libs.chart)
	implementation(libs.map.view)
	implementation(libs.play.services.location)
	implementation(libs.overpass)
	implementation(libs.cpf.validator)
	implementation(libs.androidx.datastore.preferences)
	coreLibraryDesugaring(libs.desugar)

	testImplementation(libs.junit)
	androidTestImplementation(libs.androidx.junit)
	androidTestImplementation(libs.androidx.espresso.core)
}