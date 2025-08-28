package com.training.menuapp

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign.Companion.Center
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import coil.compose.rememberAsyncImagePainter
import java.io.File


data class MenuItems(
    val name: String,
    val description: String,
    val price: Int,
    val image: String
)

@Composable
fun MenuList() {
    var list by remember { mutableStateOf(listOf<MenuItems>()) }
    var showDialog by remember { mutableStateOf(false) }
    var selectedItem by remember { mutableStateOf<MenuItems?>(null) }
    var editingItem by remember { mutableStateOf<MenuItems?>(null) }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(onClick = {
                showDialog = true
            },
                modifier = Modifier.padding(18.dp)) {
                Icon(Icons.Default.Add, contentDescription = "Add")
            }

            if(showDialog){
                CustomDialog(
                    onDismiss = { showDialog = false },
                    onConfirm = { newItem ->
                        list = list + newItem
                        showDialog = false
                    }
                )
            }

        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(list){ item->
                ItemView(
                    item,
                    onClick = {
                        editingItem = item
                    },
                    onLongClick = {
                        selectedItem = item
                    }
                )
            }
        }
        if (editingItem != null) {
            CustomDialog(
                onDismiss = { editingItem = null },
                existingItem = editingItem,
                onConfirm = { updatedItem ->
                    list = list.map {
                        if (it == editingItem) updatedItem else it
                    }
                    editingItem = null
                }
            )
        }
        selectedItem?.let { item ->
            androidx.compose.material3.AlertDialog(
                onDismissRequest = { selectedItem = null },
                title = { Text("Delete Item") },
                text = { Text("Are you sure you want to delete '${item.name}'?") },
                confirmButton = {
                    TextButton(onClick = {
                        list = list - item
                        selectedItem = null
                    }) {
                        Text("Yes")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { selectedItem = null }) {
                        Text("No")
                    }
                }
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ItemView(
    item: MenuItems,
    onClick: () -> Unit,
    onLongClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .combinedClickable(
                onClick = { onClick() },
                onLongClick = { onLongClick() }),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(8.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            if (item.image.isNotEmpty()) {
                Image(
                    painter = rememberAsyncImagePainter(item.image),
                    contentDescription = "Item Image",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                        .clip(RoundedCornerShape(12.dp)), // rounded corners
                    contentScale = ContentScale.Crop
                )
                Spacer(modifier = Modifier.height(12.dp))
            }

            Text(
                text = item.name,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = item.description,
                style = MaterialTheme.typography.bodyMedium,
                color = Color.Gray
            )
            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "₹ ${item.price}",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.secondary
            )
        }
    }
}


@Composable
fun CustomDialog(
    onDismiss: () -> Unit,
    onConfirm: (MenuItems) -> Unit,
    existingItem: MenuItems? = null)
{
    var name by remember { mutableStateOf(existingItem?.name ?: "") }
    var nameError by remember { mutableStateOf<String?>(null) }
    var description by remember { mutableStateOf(existingItem?.description ?: "") }
    var descriptionError by remember { mutableStateOf<String?>(null) }
    var price by remember { mutableStateOf(existingItem?.price?.toString() ?: "") }
    var priceError by remember { mutableStateOf<String?>(null) }

    val context = LocalContext.current

    var imageUri by remember { mutableStateOf<Uri?>(existingItem?.image?.let { Uri.parse(it) }) }
    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        if (!success) imageUri = null
    }
    fun getImageUri(): Uri {
        val file = File(context.getExternalFilesDir(null), "captured_image.jpg")
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.provider",
            file
        )
    }

    Dialog(
        onDismissRequest = { onDismiss() },
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = true,
            usePlatformDefaultWidth = false)
    ) {
        Card(
            shape = MaterialTheme.shapes.large,
            elevation = CardDefaults.cardElevation(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Column(
                modifier = Modifier
                    .background(Color.White)
                    .padding(30.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    if (existingItem == null) "Add New Item" else "Update Item",
                    style = MaterialTheme.typography.titleLarge
                )
                Spacer(modifier = Modifier.height(8.dp))

                Box(
                    modifier = Modifier
                        .size(120.dp)
                        .clip(MaterialTheme.shapes.medium)
                        .background(Color.LightGray)
                        .clickable {
                            val uri = getImageUri()
                            imageUri = uri
                            cameraLauncher.launch(uri)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    if (imageUri != null) {
                        Image(
                            painter = rememberAsyncImagePainter(imageUri),
                            contentDescription = "Item Image",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Text("Click to Capture", modifier = Modifier.padding(8.dp),
                            textAlign = Center)
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        nameError = null },
                    label = { Text("Name") },
                    placeholder = {Text("Type here...")},
                    isError = nameError != null,
                    modifier = Modifier.fillMaxWidth()
                )
                if (nameError != null) {
                    Text(
                        text = nameError ?: "",
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(start = 16.dp)
                    )
                }

                Spacer(modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp))

                OutlinedTextField(
                    value = description,
                    onValueChange = {
                        description = it
                        descriptionError = null },
                    label = { Text("Description") },
                    placeholder = {Text("Type here...")},
                    isError = descriptionError != null,
                    modifier = Modifier.fillMaxWidth()
                )
                if (descriptionError != null) {
                    Text(
                        text = descriptionError ?: "",
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(start = 16.dp)
                    )
                }

                Spacer(modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp))

                OutlinedTextField(
                    value = price,
                    onValueChange = {
                        price = it
                        priceError = null },
                    label = { Text("Price") },
                    placeholder = {Text("Type here...")},
                    isError = priceError != null,
                    modifier = Modifier.fillMaxWidth()
                )
                if (priceError != null) {
                    Text(
                        text = priceError ?: "",
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(start = 16.dp)
                    )
                }

                Spacer(modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp))

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    horizontalArrangement = Arrangement.End,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    TextButton(onClick = onDismiss) { Text("Cancel") }
                    Spacer(modifier = Modifier.width(8.dp))

                    Button(onClick = {
                        if (name.isBlank()) {
                            nameError = "Name cannot be empty"
                        } else if (description.isBlank()) {
                            descriptionError = "Description cannot be empty"
                        } else if (price.isBlank() || price.toIntOrNull() == null) {
                            priceError = "Enter valid price"
                        } else {
                            val newItem = MenuItems(
                                name = name,
                                description = description,
                                price = price.toInt(),
                                image = imageUri?.toString() ?: ""
                            )
                            onConfirm(newItem)
                        }
                    }) { Text(if (existingItem == null) "Add" else "Update") }
                }
            }
        }
    }
}


@Preview(showBackground = true)
@Composable
fun MenuListPreview() {
    MenuList()
}

@Preview(showBackground = true)
@Composable
fun ItemViewPreview() {
    ItemView(MenuItems(
        "",
        "",
        0,
        ""),
        onClick = {},
        onLongClick = {})
}

@Preview(showBackground = true)
@Composable
fun CustomDialogPreview() {
    CustomDialog(onDismiss = {}, onConfirm = {})
}