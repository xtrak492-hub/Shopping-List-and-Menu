package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong

@Keep
@IgnoreExtraProperties
data class FsShoppingList(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val themeKey: String = ListTheme.EMERALD.key,
    val iconKey: String = ListIcon.BASKET.key,
    val shoppingTypeKey: String = ShoppingType.FOOD.key,
    val linkedMenuId: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class FsShoppingItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val listId: String = "",
    val name: String = "",
    val quantity: Long = 1L,
    val checked: Boolean = false,
    val priceTesco: Double? = null,
    val priceAsda: Double? = null,
    val priceLidl: Double? = null,
    val priceMorrisons: Double? = null,
    val priceAldi: Double? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class FsMenu(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val dishesNote: String = "",
    val themeKey: String = ListTheme.AMBER.key,
    val linkedListId: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class FsMenuIngredient(
    @DocumentId val id: String = "",
    val userId: String = "",
    val menuId: String = "",
    val name: String = "",
    val quantity: Long = 1L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

/**
 * Bidirectional mapping between Firestore String document IDs and stable positive Long IDs
 * so the existing UI layer works cleanly for both Room (Offline) and Firestore (Online).
 */
private class IdBridge {
    private val strToLong = ConcurrentHashMap<String, Long>()
    private val longToStr = ConcurrentHashMap<Long, String>()
    private val nextId = AtomicLong(100_000L)

    fun toLong(docId: String): Long {
        if (docId.isBlank()) return 0L
        return strToLong.computeIfAbsent(docId) { key ->
            val assigned = nextId.getAndIncrement()
            longToStr[assigned] = key
            assigned
        }
    }

    fun toDocId(id: Long): String? = longToStr[id]
}

class FirestoreShoppingRepository(
    private val db: FirebaseFirestore,
) : ShoppingDataSource {

    private val auth = Firebase.auth
    private val listIds = IdBridge()
    private val itemIds = IdBridge()
    private val menuIds = IdBridge()
    private val ingredientIds = IdBridge()

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
        }
        return uid
    }

    private fun userRoot(uid: String) = db.collection("users").document(uid)
    private fun listsCol(uid: String) = userRoot(uid).collection("shoppingLists")
    private fun itemsCol(uid: String) = userRoot(uid).collection("shoppingItems")
    private fun menusCol(uid: String) = userRoot(uid).collection("menus")
    private fun ingredientsCol(uid: String) = userRoot(uid).collection("menuIngredients")

    private fun <T> observeCollection(
        collectionName: String,
        clazz: Class<T>,
    ): Flow<List<T>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/$collectionName"
        emitAll(
            userRoot(uid).collection(collectionName)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(clazz, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                },
        )
    }

    private val rawLists: Flow<List<ShoppingListEntity>> =
        observeCollection("shoppingLists", FsShoppingList::class.java).map { docs ->
            docs.sortedByDescending { it.updatedAt?.toDate()?.time ?: 0L }.map { it.toEntity() }
        }

    private val rawItems: Flow<List<ShoppingItemEntity>> =
        observeCollection("shoppingItems", FsShoppingItem::class.java).map { docs ->
            docs.sortedWith(
                compareBy<FsShoppingItem> { it.checked }
                    .thenBy { it.createdAt?.toDate()?.time ?: 0L },
            ).map { it.toEntity() }
        }

    private val rawMenus: Flow<List<MenuEntity>> =
        observeCollection("menus", FsMenu::class.java).map { docs ->
            docs.sortedByDescending { it.updatedAt?.toDate()?.time ?: 0L }.map { it.toEntity() }
        }

    private val rawIngredients: Flow<List<MenuIngredientEntity>> =
        observeCollection("menuIngredients", FsMenuIngredient::class.java).map { docs ->
            docs.sortedBy { it.createdAt?.toDate()?.time ?: 0L }.map { it.toEntity() }
        }

    override val listSummaries: Flow<List<ShoppingListSummary>> =
        combine(rawLists, rawItems) { lists, items ->
            val grouped = items.groupBy { it.listId }
            lists.map { list ->
                val listItems = grouped[list.id].orEmpty()
                val checkedCount = listItems.count { it.isChecked }
                val bestTotal = listItems
                    .filter { !it.isChecked }
                    .sumOf { item -> (item.cheapestStorePrice()?.second ?: 0.0) * item.quantity }
                ShoppingListSummary(
                    list = list,
                    totalCount = listItems.size,
                    checkedCount = checkedCount,
                    estimatedBestTotal = bestTotal,
                )
            }
        }

    override val menusWithIngredients: Flow<List<MenuWithIngredients>> =
        combine(rawMenus, rawIngredients, rawLists) { menus, ingredients, lists ->
            val ingMap = ingredients.groupBy { it.menuId }
            val listMap = lists.associateBy { it.id }
            menus.map { menu ->
                MenuWithIngredients(
                    menu = menu,
                    ingredients = ingMap[menu.id].orEmpty(),
                    linkedListName = menu.linkedListId?.let { listMap[it]?.name },
                )
            }
        }

    override fun observeItems(listId: Long): Flow<List<ShoppingItemEntity>> =
        rawItems.map { items -> items.filter { it.listId == listId } }

    private fun FsShoppingList.toEntity(): ShoppingListEntity = ShoppingListEntity(
        id = listIds.toLong(id),
        name = name,
        themeKey = themeKey,
        iconKey = iconKey,
        shoppingTypeKey = shoppingTypeKey,
        linkedMenuId = linkedMenuId?.takeIf { it.isNotBlank() }?.let { menuIds.toLong(it) },
        createdAt = createdAt?.toDate()?.time ?: System.currentTimeMillis(),
        updatedAt = updatedAt?.toDate()?.time ?: System.currentTimeMillis(),
    )

    private fun FsShoppingItem.toEntity(): ShoppingItemEntity = ShoppingItemEntity(
        id = itemIds.toLong(id),
        listId = listIds.toLong(listId),
        name = name,
        quantity = quantity.toInt().coerceIn(1, 99),
        isChecked = checked,
        priceTesco = priceTesco,
        priceAsda = priceAsda,
        priceLidl = priceLidl,
        priceMorrisons = priceMorrisons,
        priceAldi = priceAldi,
        createdAt = createdAt?.toDate()?.time ?: System.currentTimeMillis(),
        updatedAt = updatedAt?.toDate()?.time ?: System.currentTimeMillis(),
    )

    private fun FsMenu.toEntity(): MenuEntity = MenuEntity(
        id = menuIds.toLong(id),
        name = name,
        dishesNote = dishesNote,
        themeKey = themeKey,
        linkedListId = linkedListId?.takeIf { it.isNotBlank() }?.let { listIds.toLong(it) },
        createdAt = createdAt?.toDate()?.time ?: System.currentTimeMillis(),
        updatedAt = updatedAt?.toDate()?.time ?: System.currentTimeMillis(),
    )

    private fun FsMenuIngredient.toEntity(): MenuIngredientEntity = MenuIngredientEntity(
        id = ingredientIds.toLong(id),
        menuId = menuIds.toLong(menuId),
        name = name,
        quantity = quantity.toInt().coerceIn(1, 99),
    )

    private fun safeTypeKey(raw: String): String =
        if (raw == ShoppingType.COSHH.key) ShoppingType.COSHH.key else ShoppingType.FOOD.key

    private suspend fun <T> runWrite(
        operationType: OperationType,
        pathProvider: () -> String,
        block: suspend (String) -> T,
    ): Result<T> {
        var path = pathProvider()
        return try {
            val uid = requireUserId()
            path = pathProvider()
            Result.success(block(uid))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, operationType, path)
            Result.failure(e)
        }
    }

    override suspend fun createMenuWithLinkedList(
        name: String,
        dishesNote: String,
        themeKey: String,
        ingredients: List<DraftIngredient>,
    ): Pair<Long, Long> {
        val cleanName = name.trim().take(120)
        if (cleanName.isEmpty()) return 0L to 0L
        val cleanDishes = dishesNote.trim().take(500)
        val cleanTheme = themeKey.ifBlank { ListTheme.AMBER.key }.take(40)

        val result = runWrite(
            operationType = OperationType.CREATE,
            pathProvider = { "users/${auth.currentUser?.uid ?: "unauthenticated"}/menus" },
        ) { uid ->
            val menuRef = menusCol(uid).document()
            val listRef = listsCol(uid).document()
            val batch = db.batch()

            batch.set(
                menuRef,
                mapOf(
                    "userId" to uid,
                    "name" to cleanName,
                    "dishesNote" to cleanDishes,
                    "themeKey" to cleanTheme,
                    "linkedListId" to listRef.id,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            )
            batch.set(
                listRef,
                mapOf(
                    "userId" to uid,
                    "name" to cleanName,
                    "themeKey" to cleanTheme,
                    "iconKey" to ListIcon.DINING.key,
                    "shoppingTypeKey" to ShoppingType.FOOD.key,
                    "linkedMenuId" to menuRef.id,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            )

            ingredients.forEach { ing ->
                val ingName = ing.name.trim().take(160)
                if (ingName.isNotEmpty()) {
                    val qty = ing.quantity.coerceIn(1, 99)
                    val ingRef = ingredientsCol(uid).document()
                    batch.set(
                        ingRef,
                        mapOf(
                            "userId" to uid,
                            "menuId" to menuRef.id,
                            "name" to ingName,
                            "quantity" to qty,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        ),
                    )
                    val itemRef = itemsCol(uid).document()
                    batch.set(
                        itemRef,
                        mapOf(
                            "userId" to uid,
                            "listId" to listRef.id,
                            "name" to ingName,
                            "quantity" to qty,
                            "checked" to false,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        ),
                    )
                }
            }
            batch.commit().await()
            menuIds.toLong(menuRef.id) to listIds.toLong(listRef.id)
        }
        return result.getOrElse { throw it }
    }

    override suspend fun updateMenu(
        original: MenuEntity,
        name: String,
        dishesNote: String,
        themeKey: String,
        ingredients: List<DraftIngredient>,
    ) {
        val cleanName = name.trim().take(120)
        if (cleanName.isEmpty()) return
        val cleanDishes = dishesNote.trim().take(500)
        val cleanTheme = themeKey.ifBlank { ListTheme.AMBER.key }.take(40)
        val menuDocId = menuIds.toDocId(original.id) ?: return

        runWrite(
            operationType = OperationType.UPDATE,
            pathProvider = { "users/${auth.currentUser?.uid ?: "unauthenticated"}/menus/$menuDocId" },
        ) { uid ->
            val batch = db.batch()
            batch.update(
                menusCol(uid).document(menuDocId),
                mapOf(
                    "name" to cleanName,
                    "dishesNote" to cleanDishes,
                    "themeKey" to cleanTheme,
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            )
            val existingIngs = ingredientsCol(uid).whereEqualTo("menuId", menuDocId).get().await()
            existingIngs.documents.forEach { batch.delete(it.reference) }
            ingredients.forEach { ing ->
                val ingName = ing.name.trim().take(160)
                if (ingName.isNotEmpty()) {
                    batch.set(
                        ingredientsCol(uid).document(),
                        mapOf(
                            "userId" to uid,
                            "menuId" to menuDocId,
                            "name" to ingName,
                            "quantity" to ing.quantity.coerceIn(1, 99),
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        ),
                    )
                }
            }
            original.linkedListId?.let { listIds.toDocId(it) }?.let { linkedDocId ->
                val linkedSnap = listsCol(uid).document(linkedDocId).get().await()
                if (linkedSnap.exists()) {
                    batch.update(
                        listsCol(uid).document(linkedDocId),
                        mapOf(
                            "name" to cleanName,
                            "themeKey" to cleanTheme,
                            "updatedAt" to FieldValue.serverTimestamp(),
                        ),
                    )
                }
            }
            batch.commit().await()
        }.getOrThrow()
    }

    override suspend fun deleteMenu(menu: MenuEntity) {
        val menuDocId = menuIds.toDocId(menu.id) ?: return
        runWrite(
            operationType = OperationType.DELETE,
            pathProvider = { "users/${auth.currentUser?.uid ?: "unauthenticated"}/menus/$menuDocId" },
        ) { uid ->
            val batch = db.batch()
            val ings = ingredientsCol(uid).whereEqualTo("menuId", menuDocId).get().await()
            ings.documents.forEach { batch.delete(it.reference) }
            batch.delete(menusCol(uid).document(menuDocId))
            batch.commit().await()
        }.getOrThrow()
    }

    override suspend fun syncMenuIngredientsToList(
        menu: MenuEntity,
        explicitTargetListId: Long?,
    ): Pair<Long, Int> {
        val menuDocId = menuIds.toDocId(menu.id) ?: return 0L to 0
        val result = runWrite(
            operationType = OperationType.WRITE,
            pathProvider = { "users/${auth.currentUser?.uid ?: "unauthenticated"}/shoppingItems" },
        ) { uid ->
            val existingLinkedDocId = menu.linkedListId?.let { listIds.toDocId(it) }
            val existingLinkedExists = existingLinkedDocId != null &&
                listsCol(uid).document(existingLinkedDocId).get().await().exists()

            val targetDocId = when {
                explicitTargetListId != null -> listIds.toDocId(explicitTargetListId)
                existingLinkedExists -> existingLinkedDocId
                else -> null
            } ?: run {
                val createdRef = listsCol(uid).document()
                val batch = db.batch()
                batch.set(
                    createdRef,
                    mapOf(
                        "userId" to uid,
                        "name" to menu.name.take(120),
                        "themeKey" to menu.themeKey.take(40),
                        "iconKey" to ListIcon.DINING.key,
                        "shoppingTypeKey" to ShoppingType.FOOD.key,
                        "linkedMenuId" to menuDocId,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
                batch.update(
                    menusCol(uid).document(menuDocId),
                    mapOf(
                        "linkedListId" to createdRef.id,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
                batch.commit().await()
                createdRef.id
            }

            val ings = ingredientsCol(uid).whereEqualTo("menuId", menuDocId).get().await()
                .toObjects(FsMenuIngredient::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            val existingNames = itemsCol(uid).whereEqualTo("listId", targetDocId).get().await()
                .toObjects(FsShoppingItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .filter { !it.checked }
                .map { it.name.lowercase() }
                .toSet()

            val toInsert = ings.filter { it.name.lowercase() !in existingNames }
            if (toInsert.isNotEmpty()) {
                val batch = db.batch()
                toInsert.forEach { ing ->
                    batch.set(
                        itemsCol(uid).document(),
                        mapOf(
                            "userId" to uid,
                            "listId" to targetDocId,
                            "name" to ing.name.take(160),
                            "quantity" to ing.quantity.toInt().coerceIn(1, 99),
                            "checked" to false,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        ),
                    )
                }
                batch.update(
                    listsCol(uid).document(targetDocId),
                    mapOf("updatedAt" to FieldValue.serverTimestamp()),
                )
                batch.commit().await()
            }
            listIds.toLong(targetDocId) to toInsert.size
        }
        return result.getOrElse { throw it }
    }

    override suspend fun createList(
        name: String,
        themeKey: String,
        iconKey: String,
        shoppingTypeKey: String,
    ): Long {
        val cleanName = name.trim().take(120)
        if (cleanName.isEmpty()) return 0L
        return runWrite(
            operationType = OperationType.CREATE,
            pathProvider = { "users/${auth.currentUser?.uid ?: "unauthenticated"}/shoppingLists" },
        ) { uid ->
            val docRef = listsCol(uid).document()
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "name" to cleanName,
                    "themeKey" to themeKey.ifBlank { ListTheme.EMERALD.key }.take(40),
                    "iconKey" to iconKey.ifBlank { ListIcon.BASKET.key }.take(40),
                    "shoppingTypeKey" to safeTypeKey(shoppingTypeKey),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            listIds.toLong(docRef.id)
        }.getOrElse { throw it }
    }

    override suspend fun updateList(list: ShoppingListEntity) {
        val docId = listIds.toDocId(list.id) ?: return
        runWrite(
            operationType = OperationType.UPDATE,
            pathProvider = { "users/${auth.currentUser?.uid ?: "unauthenticated"}/shoppingLists/$docId" },
        ) { uid ->
            listsCol(uid).document(docId).update(
                mapOf(
                    "name" to list.name.trim().take(120),
                    "themeKey" to list.themeKey.take(40),
                    "iconKey" to list.iconKey.take(40),
                    "shoppingTypeKey" to safeTypeKey(list.shoppingTypeKey),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
        }.getOrThrow()
    }

    override suspend fun deleteList(list: ShoppingListEntity) {
        val docId = listIds.toDocId(list.id) ?: return
        runWrite(
            operationType = OperationType.DELETE,
            pathProvider = { "users/${auth.currentUser?.uid ?: "unauthenticated"}/shoppingLists/$docId" },
        ) { uid ->
            val batch = db.batch()
            val listItems = itemsCol(uid).whereEqualTo("listId", docId).get().await()
            listItems.documents.forEach { batch.delete(it.reference) }
            batch.delete(listsCol(uid).document(docId))
            batch.commit().await()
        }.getOrThrow()
    }

    override suspend fun duplicateList(source: ShoppingListEntity): Long {
        val srcDocId = listIds.toDocId(source.id) ?: return 0L
        return runWrite(
            operationType = OperationType.CREATE,
            pathProvider = { "users/${auth.currentUser?.uid ?: "unauthenticated"}/shoppingLists" },
        ) { uid ->
            val newRef = listsCol(uid).document()
            val batch = db.batch()
            batch.set(
                newRef,
                mapOf(
                    "userId" to uid,
                    "name" to "${source.name} Copy".take(120),
                    "themeKey" to source.themeKey.take(40),
                    "iconKey" to source.iconKey.take(40),
                    "shoppingTypeKey" to safeTypeKey(source.shoppingTypeKey),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            )
            val srcItems = itemsCol(uid).whereEqualTo("listId", srcDocId).get().await()
                .toObjects(FsShoppingItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            srcItems.forEach { item ->
                val payload = mutableMapOf<String, Any?>(
                    "userId" to uid,
                    "listId" to newRef.id,
                    "name" to item.name.take(160),
                    "quantity" to item.quantity.toInt().coerceIn(1, 99),
                    "checked" to false,
                    "priceTesco" to item.priceTesco,
                    "priceAsda" to item.priceAsda,
                    "priceLidl" to item.priceLidl,
                    "priceMorrisons" to item.priceMorrisons,
                    "priceAldi" to item.priceAldi,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null }
                batch.set(itemsCol(uid).document(), payload)
            }
            batch.commit().await()
            listIds.toLong(newRef.id)
        }.getOrElse { throw it }
    }

    override suspend fun addItem(listId: Long, name: String, quantity: Int): Long {
        val listDocId = listIds.toDocId(listId) ?: return 0L
        val cleanName = name.trim().take(160)
        if (cleanName.isEmpty()) return 0L
        return runWrite(
            operationType = OperationType.CREATE,
            pathProvider = { "users/${auth.currentUser?.uid ?: "unauthenticated"}/shoppingItems" },
        ) { uid ->
            val docRef = itemsCol(uid).document()
            val batch = db.batch()
            batch.set(
                docRef,
                mapOf(
                    "userId" to uid,
                    "listId" to listDocId,
                    "name" to cleanName,
                    "quantity" to quantity.coerceIn(1, 99),
                    "checked" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            )
            batch.update(
                listsCol(uid).document(listDocId),
                mapOf("updatedAt" to FieldValue.serverTimestamp()),
            )
            batch.commit().await()
            itemIds.toLong(docRef.id)
        }.getOrElse { throw it }
    }

    override suspend fun restoreItem(item: ShoppingItemEntity) {
        restoreItems(listOf(item))
    }

    override suspend fun restoreItems(items: List<ShoppingItemEntity>) {
        if (items.isEmpty()) return
        runWrite(
            operationType = OperationType.CREATE,
            pathProvider = { "users/${auth.currentUser?.uid ?: "unauthenticated"}/shoppingItems" },
        ) { uid ->
            val batch = db.batch()
            items.forEach { item ->
                val listDocId = listIds.toDocId(item.listId) ?: return@forEach
                val payload = mutableMapOf<String, Any?>(
                    "userId" to uid,
                    "listId" to listDocId,
                    "name" to item.name.trim().take(160),
                    "quantity" to item.quantity.coerceIn(1, 99),
                    "checked" to item.isChecked,
                    "priceTesco" to item.priceTesco?.takeIf { it > 0.0 },
                    "priceAsda" to item.priceAsda?.takeIf { it > 0.0 },
                    "priceLidl" to item.priceLidl?.takeIf { it > 0.0 },
                    "priceMorrisons" to item.priceMorrisons?.takeIf { it > 0.0 },
                    "priceAldi" to item.priceAldi?.takeIf { it > 0.0 },
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null }
                batch.set(itemsCol(uid).document(), payload)
            }
            items.firstOrNull()?.listId?.let { listIds.toDocId(it) }?.let { listDocId ->
                batch.update(
                    listsCol(uid).document(listDocId),
                    mapOf("updatedAt" to FieldValue.serverTimestamp()),
                )
            }
            batch.commit().await()
        }.getOrThrow()
    }

    override suspend fun updateItem(item: ShoppingItemEntity) {
        val docId = itemIds.toDocId(item.id) ?: return
        runWrite(
            operationType = OperationType.UPDATE,
            pathProvider = { "users/${auth.currentUser?.uid ?: "unauthenticated"}/shoppingItems/$docId" },
        ) { uid ->
            val batch = db.batch()
            batch.update(
                itemsCol(uid).document(docId),
                mapOf(
                    "name" to item.name.trim().take(160),
                    "quantity" to item.quantity.coerceIn(1, 99),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            )
            listIds.toDocId(item.listId)?.let { listDocId ->
                batch.update(
                    listsCol(uid).document(listDocId),
                    mapOf("updatedAt" to FieldValue.serverTimestamp()),
                )
            }
            batch.commit().await()
        }.getOrThrow()
    }

    override suspend fun updateItemPrices(
        item: ShoppingItemEntity,
        tesco: Double?,
        asda: Double?,
        lidl: Double?,
        morrisons: Double?,
        aldi: Double?,
    ) {
        val docId = itemIds.toDocId(item.id) ?: return
        fun priceOrDelete(v: Double?): Any = v?.takeIf { it > 0.0 && it <= 99999.0 } ?: FieldValue.delete()
        runWrite(
            operationType = OperationType.UPDATE,
            pathProvider = { "users/${auth.currentUser?.uid ?: "unauthenticated"}/shoppingItems/$docId" },
        ) { uid ->
            val batch = db.batch()
            batch.update(
                itemsCol(uid).document(docId),
                mapOf(
                    "priceTesco" to priceOrDelete(tesco),
                    "priceAsda" to priceOrDelete(asda),
                    "priceLidl" to priceOrDelete(lidl),
                    "priceMorrisons" to priceOrDelete(morrisons),
                    "priceAldi" to priceOrDelete(aldi),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            )
            listIds.toDocId(item.listId)?.let { listDocId ->
                batch.update(
                    listsCol(uid).document(listDocId),
                    mapOf("updatedAt" to FieldValue.serverTimestamp()),
                )
            }
            batch.commit().await()
        }.getOrThrow()
    }

    override suspend fun deleteItem(item: ShoppingItemEntity) {
        val docId = itemIds.toDocId(item.id) ?: return
        runWrite(
            operationType = OperationType.DELETE,
            pathProvider = { "users/${auth.currentUser?.uid ?: "unauthenticated"}/shoppingItems/$docId" },
        ) { uid ->
            val batch = db.batch()
            batch.delete(itemsCol(uid).document(docId))
            listIds.toDocId(item.listId)?.let { listDocId ->
                batch.update(
                    listsCol(uid).document(listDocId),
                    mapOf("updatedAt" to FieldValue.serverTimestamp()),
                )
            }
            batch.commit().await()
        }.getOrThrow()
    }

    override suspend fun toggleChecked(item: ShoppingItemEntity) {
        val docId = itemIds.toDocId(item.id) ?: return
        runWrite(
            operationType = OperationType.UPDATE,
            pathProvider = { "users/${auth.currentUser?.uid ?: "unauthenticated"}/shoppingItems/$docId" },
        ) { uid ->
            val batch = db.batch()
            batch.update(
                itemsCol(uid).document(docId),
                mapOf(
                    "checked" to !item.isChecked,
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            )
            listIds.toDocId(item.listId)?.let { listDocId ->
                batch.update(
                    listsCol(uid).document(listDocId),
                    mapOf("updatedAt" to FieldValue.serverTimestamp()),
                )
            }
            batch.commit().await()
        }.getOrThrow()
    }

    override suspend fun adjustQuantity(item: ShoppingItemEntity, delta: Int) {
        val newQty = (item.quantity + delta).coerceIn(1, 99)
        if (newQty == item.quantity) return
        val docId = itemIds.toDocId(item.id) ?: return
        runWrite(
            operationType = OperationType.UPDATE,
            pathProvider = { "users/${auth.currentUser?.uid ?: "unauthenticated"}/shoppingItems/$docId" },
        ) { uid ->
            val batch = db.batch()
            batch.update(
                itemsCol(uid).document(docId),
                mapOf(
                    "quantity" to newQty,
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            )
            listIds.toDocId(item.listId)?.let { listDocId ->
                batch.update(
                    listsCol(uid).document(listDocId),
                    mapOf("updatedAt" to FieldValue.serverTimestamp()),
                )
            }
            batch.commit().await()
        }.getOrThrow()
    }

    override suspend fun clearChecked(listId: Long): List<ShoppingItemEntity> {
        val listDocId = listIds.toDocId(listId) ?: return emptyList()
        return runWrite(
            operationType = OperationType.DELETE,
            pathProvider = { "users/${auth.currentUser?.uid ?: "unauthenticated"}/shoppingItems" },
        ) { uid ->
            val checkedDocs = itemsCol(uid)
                .whereEqualTo("listId", listDocId)
                .get()
                .await()
                .toObjects(FsShoppingItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .filter { it.checked }

            if (checkedDocs.isNotEmpty()) {
                val batch = db.batch()
                checkedDocs.forEach { doc ->
                    batch.delete(itemsCol(uid).document(doc.id))
                }
                batch.update(
                    listsCol(uid).document(listDocId),
                    mapOf("updatedAt" to FieldValue.serverTimestamp()),
                )
                batch.commit().await()
            }
            checkedDocs.map { it.toEntity() }
        }.getOrElse { throw it }
    }

    override suspend fun uncheckAll(listId: Long) {
        val listDocId = listIds.toDocId(listId) ?: return
        runWrite(
            operationType = OperationType.UPDATE,
            pathProvider = { "users/${auth.currentUser?.uid ?: "unauthenticated"}/shoppingItems" },
        ) { uid ->
            val checkedDocs = itemsCol(uid)
                .whereEqualTo("listId", listDocId)
                .get()
                .await()
                .toObjects(FsShoppingItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .filter { it.checked }

            if (checkedDocs.isNotEmpty()) {
                val batch = db.batch()
                checkedDocs.forEach { doc ->
                    batch.update(
                        itemsCol(uid).document(doc.id),
                        mapOf(
                            "checked" to false,
                            "updatedAt" to FieldValue.serverTimestamp(),
                        ),
                    )
                }
                batch.update(
                    listsCol(uid).document(listDocId),
                    mapOf("updatedAt" to FieldValue.serverTimestamp()),
                )
                batch.commit().await()
            }
        }.getOrThrow()
    }
}
