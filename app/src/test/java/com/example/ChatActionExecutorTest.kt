package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.ai.ChatActionExecutor
import com.example.data.BasketDatabase
import com.example.data.ShoppingRepository
import kotlinx.coroutines.test.runTest
import org.json.JSONArray
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ChatActionExecutorTest {

    private lateinit var db: BasketDatabase
    private lateinit var repository: ShoppingRepository
    private lateinit var executor: ChatActionExecutor

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, BasketDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = ShoppingRepository(db.shoppingDao())
        executor = ChatActionExecutor(repository)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun addRemoveTickAndCrossListActionsWorkOnRoomDb() = runTest {
        // 1. Add two items when no list exists yet -> auto-creates "Shopping List"
        val addJson = JSONArray()
            .put(JSONObject().put("type", "add_item").put("name", "Milk").put("quantity", 1))
            .put(JSONObject().put("type", "add_item").put("name", "Eggs").put("quantity", 2))

        val addResult = executor.executeActions(addJson, activeListId = null)
        assertEquals(2, addResult.createdOrModifiedCount)
        assertTrue(addResult.failedSummaries.isEmpty())

        val lists = repository.getAllListsOnce()
        assertEquals(1, lists.size)
        val mainListId = lists.first().id
        val itemsAfterAdd = repository.getItemsForListOnce(mainListId)
        assertEquals(2, itemsAfterAdd.size)

        // 2. Adding duplicate unticked item bumps quantity
        val bumpJson = JSONArray()
            .put(JSONObject().put("type", "add_item").put("name", "milk").put("quantity", 1))
        executor.executeActions(bumpJson, activeListId = mainListId)
        val milkAfterBump = repository.getItemsForListOnce(mainListId).first { it.name.equals("Milk", ignoreCase = true) }
        assertEquals(2, milkAfterBump.quantity)

        // 3. Tick off Eggs using singular "egg"
        val tickJson = JSONArray()
            .put(JSONObject().put("type", "tick_item").put("name", "egg"))
        val tickResult = executor.executeActions(tickJson, activeListId = mainListId)
        assertEquals(1, tickResult.createdOrModifiedCount)
        assertTrue(repository.getItemsForListOnce(mainListId).first { it.name.equals("Eggs", ignoreCase = true) }.isChecked)

        // 4. Create COSHH list so active list changes, then remove Milk from the other list
        val coshhJson = JSONArray()
            .put(JSONObject().put("type", "create_list").put("name", "Kitchen Cleaning").put("shoppingType", "COSHH"))
        val coshhResult = executor.executeActions(coshhJson, activeListId = mainListId)
        val coshhListId = coshhResult.suggestedActiveListId!!

        val removeCrossList = JSONArray()
            .put(JSONObject().put("type", "remove_item").put("name", "milk"))
        val removeResult = executor.executeActions(removeCrossList, activeListId = coshhListId)
        assertEquals(1, removeResult.createdOrModifiedCount)
        assertTrue(repository.getItemsForListOnce(mainListId).none { it.name.equals("Milk", ignoreCase = true) })

        // 5. Removing missing item reports honest failure instead of silently succeeding
        val missingJson = JSONArray()
            .put(JSONObject().put("type", "remove_item").put("name", "Unicorn"))
        val missingResult = executor.executeActions(missingJson, activeListId = coshhListId)
        assertEquals(0, missingResult.createdOrModifiedCount)
        assertEquals(1, missingResult.failedSummaries.size)
    }

    @Test
    fun createMenuCreatesLinkedListAndChatHistoryPersists() = runTest {
        val menuJson = JSONArray().put(
            JSONObject()
                .put("type", "create_menu")
                .put("name", "Friday Dinner")
                .put("dishesNote", "Spaghetti bolognese")
                .put(
                    "ingredients",
                    JSONArray()
                        .put(JSONObject().put("name", "Spaghetti").put("quantity", 1))
                        .put(JSONObject().put("name", "Beef mince").put("quantity", 1)),
                ),
        )
        val result = executor.executeActions(menuJson, activeListId = null)
        assertEquals(1, result.createdOrModifiedCount)

        val menus = repository.getAllMenusOnce()
        assertEquals(1, menus.size)
        assertEquals("Friday Dinner", menus.first().name)
        val linkedList = repository.getAllListsOnce().first { it.name == "Friday Dinner" }
        assertEquals(2, repository.getItemsForListOnce(linkedList.id).size)

        repository.saveChatMessage("Create Friday Dinner menu", isUser = true)
        repository.saveChatMessage("Done!", isUser = false, actionsSummary = result.summaries.joinToString("\n"))
        val saved = repository.getRecentChatMessagesOnce(20)
        assertEquals(2, saved.size)
        assertTrue(saved.last().actionsSummary.contains("Friday Dinner"))
    }
}
