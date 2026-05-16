# 微信风格消息气泡 + 分页加载设计

**日期**: 2026-05-15
**主题**: 聊天消息 UI 改版与历史消息分页加载

## 背景

当前消息列表使用简单的 `FrameLayout` + `layout_gravity` 实现左右对齐，视觉上较为简陋。需要升级为微信风格的圆角气泡卡片。同时当前会话加载时会一次性加载所有历史消息，当消息量较大时性能不佳，需要实现分页加载。

## 目标

1. **微信风格消息气泡**：用户消息右对齐蓝色气泡，助手消息左对齐白色/灰色气泡，无头像、无角色名、无时间戳
2. **分页加载历史消息**：默认加载最近 20 条，向上滑动到顶部时加载更早的 20 条

## 方案选择

### 消息气泡：ConstraintLayout + CardView 方案

- **用户消息**：右侧对齐，蓝色背景（`#007AFF`），白色文字，圆角 12dp，最大宽度 70% 屏幕
- **助手消息**：左侧对齐，白色背景（`#FFFFFF`），深色文字，圆角 12dp，带 1dp 灰色边框，最大宽度 70% 屏幕
- **图片消息**：保持现有逻辑，但使用圆角矩形遮罩
- **Typing 指示器**：复用助手消息气泡样式

### 分页加载：Room LIMIT/OFFSET + RecyclerView 滚动监听

- **数据层**：`MessageDao` 新增带 `LIMIT`/`OFFSET` 的查询方法
- **UI 层**：`RecyclerView.OnScrollListener` 检测是否滚动到顶部，触发加载更多
- **加载状态**：顶部显示旋转进度条表示正在加载历史消息

## 架构变更

### 1. 布局文件变更

#### `item_message_text.xml`（用户消息）

```xml
<androidx.constraintlayout.widget.ConstraintLayout>
    <!-- 右侧气泡 -->
    <androidx.cardview.widget.CardView
        app:cardBackgroundColor="#007AFF"
        app:cardCornerRadius="12dp"
        app:cardElevation="0dp"
        app:layout_constraintEnd_toEndOf="parent"
        app:layout_constraintTop_toTopOf="parent"
        app:layout_constraintBottom_toBottomOf="parent"
        android:layout_marginEnd="12dp"
        android:layout_marginVertical="4dp"
        android:maxWidth="280dp">
        
        <TextView
            android:textColor="#FFFFFF"
            android:padding="10dp"
            android:textSize="15sp" />
    </androidx.cardview.widget.CardView>
</androidx.constraintlayout.widget.ConstraintLayout>
```

#### `item_message_text_assistant.xml`（助手消息）

与上面类似，但：
- `app:layout_constraintStart_toStartOf="parent"`
- `app:cardBackgroundColor="#FFFFFF"`
- `android:textColor="#333333"`
- 添加灰色边框 `app:cardStrokeColor="#E5E5E5" app:cardStrokeWidth="1dp"`

#### `item_message_image.xml`（图片消息）

同样使用 `CardView` 包裹 `ImageView`，圆角 8dp，左右对齐按角色区分。

#### `item_loading_more.xml`（顶部加载更多进度条）

```xml
<LinearLayout android:gravity="center" android:padding="12dp">
    <ProgressBar android:layout_width="24dp" android:layout_height="24dp" />
    <TextView android:text="加载中..." android:layout_marginStart="8dp" />
</LinearLayout>
```

### 2. MessageAdapter 改造

**ViewType 重新设计：**

| ViewType | 值 | 说明 |
|---|---|---|
| TYPE_USER_TEXT | 0 | 用户文字消息（蓝色右气泡） |
| TYPE_ASSISTANT_TEXT | 1 | 助手文字消息（白色左气泡） |
| TYPE_USER_IMAGE | 2 | 用户图片消息 |
| TYPE_ASSISTANT_IMAGE | 3 | 助手图片消息 |
| TYPE_FILE | 4 | 文件消息 |
| TYPE_TYPING | 5 | 打字指示器 |
| TYPE_LOADING_MORE | 6 | 顶部"加载更多"进度条 |

**关键变更：**
- `getItemViewType()` 需要结合 `role` 和 `contentType` 判断
- 增加 `isLoadingMore` 标志，为 true 时在列表头部插入 `TYPE_LOADING_MORE` item
- `onBindViewHolder` 中处理各类型气泡样式

### 3. MessageDao 分页查询

新增方法：

```java
@Query("SELECT id, sessionId, role, contentType, " +
    "substr(content, 1, 200000) AS content, fileUrl, createdAt " +
    "FROM messages WHERE sessionId = :sessionId ORDER BY createdAt DESC LIMIT :limit OFFSET :offset")
List<MessageEntity> getMessagesBySessionIdPaged(String sessionId, int limit, int offset);

@Query("SELECT COUNT(*) FROM messages WHERE sessionId = :sessionId")
int getMessageCountSync(String sessionId);
```

注意：查询用 `DESC`（最新在前），加载后 UI 层再反转回 `ASC`（时间正序）。

### 4. ChatRepository 分页加载

新增：

```java
public void loadMessagesPaged(String sessionId, int page, int pageSize, 
                               MessageListCallback callback) {
    executor.execute(() -> {
        int offset = page * pageSize;
        List<MessageEntity> entities = messageDao.getMessagesBySessionIdPaged(
            sessionId, pageSize, offset);
        // 查询结果是 DESC，需要反转回 ASC
        Collections.reverse(entities);
        List<Message> list = new ArrayList<>();
        for (MessageEntity e : entities) {
            list.add(new Message(...));
        }
        boolean hasMore = messageDao.getMessageCountSync(sessionId) > offset + entities.size();
        mainHandler.post(() -> callback.onLoaded(list, hasMore));
    });
}

public interface MessageListCallback {
    void onLoaded(List<Message> messages, boolean hasMore);
}
```

### 5. ChatViewModel 分页管理

新增状态：

```java
private int currentPage = 0;
private static final int PAGE_SIZE = 20;
private boolean hasMoreMessages = false;
private boolean isLoadingMore = false;
private final MutableLiveData<Boolean> loadingMore = new MutableLiveData<>(false);
```

方法：

```java
public void loadInitialMessages(String sessionId) {
    currentPage = 0;
    chatRepository.loadMessagesPaged(sessionId, 0, PAGE_SIZE, 
        (messages, hasMore) -> {
            this.hasMoreMessages = hasMore;
            this.messages.setValue(messages);
        });
}

public void loadMoreMessages() {
    if (isLoadingMore || !hasMoreMessages) return;
    isLoadingMore = true;
    loadingMore.setValue(true);
    currentPage++;
    chatRepository.loadMessagesPaged(sessionId, currentPage, PAGE_SIZE,
        (newMessages, hasMore) -> {
            this.hasMoreMessages = hasMore;
            List<Message> current = this.messages.getValue();
            if (current == null) current = new ArrayList<>();
            // 新加载的是更早的消息，插入到列表头部
            current.addAll(0, newMessages);
            this.messages.setValue(current);
            isLoadingMore = false;
            loadingMore.setValue(false);
        });
}
```

### 6. ChatFragment 滚动监听

```java
binding.messageList.addOnScrollListener(new RecyclerView.OnScrollListener() {
    @Override
    public void onScrolled(@NonNull RecyclerView recyclerView, int dx, int dy) {
        super.onScrolled(recyclerView, dx, dy);
        LinearLayoutManager layoutManager = 
            (LinearLayoutManager) recyclerView.getLayoutManager();
        if (layoutManager != null && layoutManager.findFirstVisibleItemPosition() == 0) {
            // 滚动到顶部，加载更多
            viewModel.loadMoreMessages();
        }
    }
});
```

同时观察 `loadingMore` LiveData，控制 Adapter 的 `isLoadingMore` 状态以显示/隐藏顶部进度条。

## 数据流时序

### 首次进入会话

```
ChatFragment.onViewCreated()
  ↓
ChatViewModel.loadInitialMessages(sessionId)
  ↓
ChatRepository.loadMessagesPaged(sessionId, 0, 20)
  ↓
Room: SELECT ... ORDER BY createdAt DESC LIMIT 20 OFFSET 0
  ↓
反转列表 → callback.onLoaded(messages, hasMore)
  ↓
messages.setValue(list) → UI 刷新
  ↓
RecyclerView 滚动到底部（最新消息可见）
```

### 上滑加载更多

```
用户向上滑动到顶部
  ↓
RecyclerView.OnScrollListener 触发
  ↓
ChatViewModel.loadMoreMessages()
  ↓
loadingMore.setValue(true) → 显示顶部进度条
  ↓
ChatRepository.loadMessagesPaged(sessionId, page++, 20)
  ↓
新消息插入列表头部
  ↓
messages.setValue(updatedList)
  ↓
loadingMore.setValue(false) → 隐藏进度条
  ↓
RecyclerView 保持当前滚动位置（不跳动）
```

## 兼容性

- **CardView**：添加 `androidx.cardview:cardview:1.0.0` 依赖（或 Material CardView）
- **ConstraintLayout**：已有依赖
- **分页查询**：Room 支持 LIMIT/OFFSET，兼容 minSdk 31

## 关键注意事项

1. **滚动位置保持**：加载更多后插入头部，需要记录加载前的第一个可见 item 的 position 和 offset，加载后恢复，避免列表跳动
2. **Stream 消息**：新发送的消息仍然实时追加到列表尾部，不受分页影响
3. **会话切换**：切换会话时重置 `currentPage = 0`，重新加载初始页
4. **空会话**：无消息时显示空状态提示（可选）

## 相关文件

- `app/build.gradle.kts` — 添加 CardView 依赖
- `app/src/main/res/layout/item_message_text.xml` — 用户气泡布局（重做）
- `app/src/main/res/layout/item_message_text_assistant.xml` — 助手气泡布局（新建）
- `app/src/main/res/layout/item_message_image.xml` — 图片气泡布局（重做）
- `app/src/main/res/layout/item_loading_more.xml` — 加载更多进度条（新建）
- `app/src/main/res/drawable/bg_user_bubble.xml` — 用户气泡背景（可选，若用 CardView 则不需要）
- `app/src/main/java/com/example/carchat/data/local/dao/MessageDao.java` — 新增分页查询
- `app/src/main/java/com/example/carchat/data/repository/ChatRepository.java` — 新增分页加载
- `app/src/main/java/com/example/carchat/ui/chat/ChatViewModel.java` — 分页状态管理
- `app/src/main/java/com/example/carchat/ui/chat/ChatFragment.java` — 滚动监听
- `app/src/main/java/com/example/carchat/ui/chat/MessageAdapter.java` — 气泡样式 + loading more
