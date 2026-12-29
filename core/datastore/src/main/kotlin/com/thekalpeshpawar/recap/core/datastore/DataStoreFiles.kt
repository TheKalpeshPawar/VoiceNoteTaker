package com.thekalpeshpawar.recap.core.datastore

/** File names of the app's DataStore files, inside `filesDir/datastore/`. */
object DataStoreFiles {
    /** Settings file holding [RecapPreferences]. */
    const val PREFERENCES = "recap_preferences.pb"

    /** Key file holding [StoredApiKey]; left out of every backup. */
    const val API_KEY = "api_key.pb"
}
