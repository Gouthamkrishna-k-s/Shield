package com.vntgks.shield

import android.content.Context
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContactsScreen(navController: NavHostController) {

    val context = LocalContext.current
    val sharedPref = context.getSharedPreferences("contacts", Context.MODE_PRIVATE)

    var phone1 by remember { mutableStateOf(sharedPref.getString("phone1", "") ?: "") }
    var phone2 by remember { mutableStateOf(sharedPref.getString("phone2", "") ?: "") }
    var phone3 by remember { mutableStateOf(sharedPref.getString("phone3", "") ?: "") }

    Scaffold(
        topBar = { TopAppBar(title = { Text("Emergency Contacts") }) }
    ) { paddingValues ->

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp)
        ) {

            OutlinedTextField(
                value = phone1,
                onValueChange = { phone1 = it },
                label = { Text("Primary Contact") },
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = phone2,
                onValueChange = { phone2 = it },
                label = { Text("Secondary Contact") },
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = phone3,
                onValueChange = { phone3 = it },
                label = { Text("Third Contact") },
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(20.dp))

            Button(
                onClick = {
                    sharedPref.edit().apply {
                        putString("phone1", phone1)
                        putString("phone2", phone2)
                        putString("phone3", phone3)
                        apply()
                    }
                    navController.popBackStack()
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Save Contacts")
            }
        }
    }
}
