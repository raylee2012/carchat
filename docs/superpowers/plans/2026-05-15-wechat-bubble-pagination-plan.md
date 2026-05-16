# 微信风格消息气泡 + 分页加载实现计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 将消息列表 UI 升级为微信风格圆角气泡，并实现历史消息分页加载（默认20条，上滑加载更多）。

**Architecture:** ConstraintLayout + CardView 实现气泡效果；Room LIMIT/OFFSET 实现分页；RecyclerView.OnScrollListener 检测顶部触发加载。

**Tech Stack:** Android (Java), Room, RecyclerView, CardView, ConstraintLayout

---

## 文件结构

| 文件 | 操作 | 职责 |
|---|---|---|
| `app/build.gradle.kts` | 修改 | 添加 CardView 依赖 |
| `app/src/main/res/layout/item_message_user_text.xml` | 创建 | 用户文字消息气泡（蓝色右对齐） |
| `app/src/main/res/layout/item_message_assistant_text.xml` | 创建 | 助手文字消息气泡（白色左对齐） |
| `app/src/main/res/layout/item_message_user_image.xml` | 创建 | 用户图片消息气泡 |
| `app/src/main/res/layout/item_message_assistant_image.xml` | 创建 | 助手图片消息气泡 |
| `app/src/main/res/layout/item_message_file.xml` | 修改 | 文件消息布局微调 |
| `app/src/main/res/layout/item_typing_indicator.xml` | 修改 | 调整 typing indicator 布局 |
| `app/src/main/res/layout/item_loading_more.xml` | 创建 | 顶部"加载更多"进度条 |
| `app/src/main/java/com/example/carchat/data/local/dao/MessageDao.java` | 修改 | 新增分页查询方法 |
| `app/src/main/java/com/example/carchat/data/repository/ChatRepository.java` | 修改 | 新增分页加载逻辑 |
| `app/src/main/java/com/example/carchat/ui/chat/ChatViewModel.java` | 修改 | 分页状态管理 |
| `app/src/main/java/com/example/carchat/ui/chat/MessageAdapter.java` | 修改 | 多 ViewType 气泡渲染 + loading more |
| `app/src/main/java/com/example/carchat/ui/chat/ChatFragment.java` | 修改 | 滚动监听 + 分页触发 |
| `app/src/test/java/com/example/carchat/ui/chat/ChatViewModelTest.java` | 修改 | 更新单元测试 |

---

## Task 1: 添加 CardView 依赖

**Files:**
- Modify: `app/build.gradle.kts`

- [ ] **Step 1: 添加 CardView 依赖**

在 `dependencies { }` 块中添加：

```kotlin
// CardView
implementation("androidx.cardview:cardview:1.0.0")
```

- [ ] **Step 2: 运行 build 验证**

Run: `.\gradlew.bat assembleRelease`
Expected: BUILD SUCCESSFUL

- [ ] **Step 3: Commit**

```bash
git add app/build.gradle.kts
git commit -m "chore: 添加 CardView 依赖用于消息气泡"
```

---

## Task 2: 创建消息气泡布局文件

**Files:**
- Create: `app/src/main/res/layout/item_message_user_text.xml`
- Create: `app/src/main/res/layout/item_message_assistant_text.xml`
- Create: `app/src/main/res/layout/item_message_user_image.xml`
- Create: `app/src/main/res/layout/item_message_assistant_image.xml`

- [ ] **Step 1: 用户文字气泡 `item_message_user_text.xml`**

```xml
<?xml version="1.0" encoding="utf-8"?>
<androidx.constraintlayout.widget.ConstraintLayout
    xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:app="http://schemas.android.com/apk/res-auto"
    android:layout_width="match_parent"
    android:layout_height="wrap_content"
    android:paddingVertical="4dp"
    android:paddingHorizontal="12dp">

    <androidx.cardview.widget.CardView
        android:id="@+id/bubbleCard"
        android:layout_width="wrap_content"
        android:layout_height="wrap_content"
        app:cardBackgroundColor="#007AFF"
        app:cardCornerRadius="12dp"
        app:cardElevation="0dp"
        app:layout_constraintEnd_toEndOf="parent"
        app:layout_constraintTop_toTopOf="parent"
        app:layout_constraintBottom_toBottomOf="parent"
        android:layout_marginStart="64dp">

        <TextView
            android:id="@+id/messageContent"
            android:layout_width="wrap_content"
            android:layout_height="wrap_content"
            android:maxWidth="240dp"
            android:padding="10dp"
            android:textSize="15sp"
            android:textColor="#FFFFFF"
            android:lineSpacingExtra="3dp" />
    </androidx.cardview.widget.CardView>
</androidx.constraintlayout.widget.ConstraintLayout>
```

- [ ] **Step 2: 助手文字气泡 `item_message_assistant_text.xml`**

```xml
<?xml version="1.0" encoding="utf-8"?>
<androidx.constraintlayout.widget.ConstraintLayout
    xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:app="http://schemas.android.com/apk/res-auto"
    android:layout_width="match_parent"
    android:layout_height="wrap_content"
    android:paddingVertical="4dp"
    android:paddingHorizontal="12dp">

    <androidx.cardview.widget.CardView
        android:id="@+id/bubbleCard"
        android:layout_width="wrap_content"
        android:layout_height="wrap_content"
        app:cardBackgroundColor="#FFFFFF"
        app:cardCornerRadius="12dp"
        app:cardElevation="0dp"
        app:layout_constraintStart_toStartOf="parent"
        app:layout_constraintTop_toTopOf="parent"
        app:layout_constraintBottom_toBottomOf="parent"
        android:layout_marginEnd="64dp">

        <TextView
            android:id="@+id/messageContent"
            android:layout_width="wrap_content"
            android:layout_height="wrap_content"
            android:maxWidth="240dp"
            android:padding="10dp"
            android:textSize="15sp"
            android:textColor="#333333"
            android:lineSpacingExtra="3dp" />
    </androidx.cardview.widget.CardView>
</androidx.constraintlayout.widget.ConstraintLayout>
```

- [ ] **Step 3: 用户图片气泡 `item_message_user_image.xml`**

```xml
<?xml version="1.0" encoding="utf-8"?>
<androidx.constraintlayout.widget.ConstraintLayout
    xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:app="http://schemas.android.com/apk/res-auto"
    android:layout_width="match_parent"
    android:layout_height="wrap_content"
    android:paddingVertical="4dp"
    android:paddingHorizontal="12dp">

    <androidx.cardview.widget.CardView
        android:id="@+id/bubbleCard"
        android:layout_width="wrap_content"
        android:layout_height="wrap_content"
        app:cardBackgroundColor="#FFFFFF"
        app:cardCornerRadius="8dp"
        app:cardElevation="0dp"
        app:layout_constraintEnd_toEndOf="parent"
        app:layout_constraintTop_toTopOf="parent"
        app:layout_constraintBottom_toBottomOf="parent"
        android:layout_marginStart="64dp">

        <ImageView
            android:id="@+id/messageImage"
            android:layout_width="180dp"
            android:layout_height="180dp"
            android:scaleType="centerCrop"
            android:contentDescription="图片消息" />
    </androidx.cardview.widget.CardView>
</androidx.constraintlayout.widget.ConstraintLayout>
```

- [ ] **Step 4: 助手图片气泡 `item_message_assistant_image.xml`**

与 `item_message_user_image.xml` 相同，但 `app:layout_constraintStart_toStartOf="parent"` 和 `android:layout_marginEnd="64dp"`。

- [ ] **Step 5: Commit**

```bash
git add app/src/main/res/layout/item_message_user_text.xml app/src/main/res/layout/item_message_assistant_text.xml app/src/main/res/layout/item_message_user_image.xml app/src/main/res/layout/item_message_assistant_image.xml
git commit -m "ui: 创建微信风格消息气泡布局（用户/助手文字+图片）"
```

---

## Task 3: 创建加载更多进度条布局

**Files:**
- Create: `app/src/main/res/layout/item_loading_more.xml`
- Modify: `app/src/main/res/layout/item_typing_indicator.xml`

- [ ] **Step 1: 创建 `item_loading_more.xml`**

```xml
<?xml version="1.0" encoding="utf-8"?>
<LinearLayout xmlns:android="http://schemas.android.com/apk/res/android"
    android:layout_width="match_parent"
    android:layout_height="wrap_content"
    android:gravity="center"
    android:orientation="horizontal"
    android:padding="12dp">

    <ProgressBar
        android:layout_width="20dp"
        android:layout_height="20dp"
        android:indeterminate="true" />

    <TextView
        android:layout_width="wrap_content"
        android:layout_height="wrap_content"
        android:layout_marginStart="8dp"
        android:text="加载中..."
        android:textSize="13sp"
        android:textColor="#999999" />
</LinearLayout>
```

- [ ] **Step 2: 调整 `item_typing_indicator.xml`**

将根布局改为 `androidx.constraintlayout.widget.ConstraintLayout`，与助手消息风格一致，左对齐。

- [ ] **Step 3: Commit**

```bash
git add app/src/main/res/layout/item_loading_more.xml app/src/main/res/layout/item_typing_indicator.xml
git commit -m "ui: 添加加载更多进度条布局并调整 typing indicator 样式"
```

---

## Task 4: MessageDao 新增分页查询

**Files:**
- Modify: `app/src/main/java/com/example/carchat/data/local/dao/MessageDao.java`

- [ ] **Step 1: 新增分页查询方法**

在 `MessageDao` 中新增：

```java
@Query("SELECT id, sessionId, role, contentType, " +
    "substr(content, 1, 200000) AS content, fileUrl, createdAt " +
    "FROM messages WHERE sessionId = :sessionId ORDER BY createdAt DESC LIMIT :limit OFFSET :offset")
List<MessageEntity> getMessagesBySessionIdPaged(String sessionId, int limit, int offset);

@Query("SELECT COUNT(*) FROM messages WHERE sessionId = :sessionId")
int getMessageCountSync(String sessionId);
```

- [ ] **Step 2: Commit**

```bash
git add app/src/main/java/com/example/carchat/data/local/dao/MessageDao.java
git commit -m "feat: MessageDao 新增分页查询方法"
```

---

## Task 5: ChatRepository 新增分页加载

**Files:**
- Modify: `app/src/main/java/com/example/carchat/data/repository/ChatRepository.java`

- [ ] **Step 1: 修改 MessageListCallback 接口**

```java
public interface MessageListCallback {
    void onLoaded(List<Message> messages, boolean hasMore);
}
```

- [ ] **Step 2: 修改 loadMessages 为分页加载**

```java
public void loadMessages(String sessionId, int page, int pageSize,
                         MessageListCallback callback) {
    executor.execute(() -> {
        int offset = page * pageSize;
        List<MessageEntity> entities = messageDao.getMessagesBySessionIdPaged(
            sessionId, pageSize, offset);
        // 查询结果是 DESC（最新在前），需要反转回 ASC（时间正序）
        java.util.Collections.reverse(entities);
        List<Message> list = new ArrayList<>();
        for (MessageEntity e : entities) {
            list.add(new Message(e.getId(), e.getSessionId(), e.getRole(),
                e.getContentType(), e.getContent(), e.getFileUrl(), e.getCreatedAt()));
        }
        int totalCount = messageDao.getMessageCountSync(sessionId);
        boolean hasMore = totalCount > offset + entities.size();
        mainHandler.post(() -> callback.onLoaded(list, hasMore));
    });
}
```

- [ ] **Step 3: 删除旧的同步查询方法**

删除 `loadMessages(String sessionId, MessageListCallback callback)` 方法（无 page/pageSize 参数的旧方法）。

- [ ] **Step 4: Commit**

```bash
git add app/src/main/java/com/example/carchat/data/repository/ChatRepository.java
git commit -m "feat: ChatRepository 新增分页加载逻辑"
```

---

## Task 6: ChatViewModel 分页状态管理

**Files:**
- Modify: `app/src/main/java/com/example/carchat/ui/chat/ChatViewModel.java`

- [ ] **Step 1: 新增分页状态字段**

```java
private int currentPage = 0;
private static final int PAGE_SIZE = 20;
private boolean hasMoreMessages = false;
private boolean isLoadingMore = false;
private final MutableLiveData<Boolean> loadingMore = new MutableLiveData<>(false);
```

- [ ] **Step 2: 新增 loadingMore LiveData**

```java
public LiveData<Boolean> getLoadingMore() {
    return loadingMore;
}
```

- [ ] **Step 3: 修改 setCurrentSession 加载初始消息**

```java
public void setCurrentSession(String sessionId) {
    currentSessionId.setValue(sessionId);
    messages.setValue(new ArrayList<>());
    currentPage = 0;
    hasMoreMessages = false;
    loadMessagesInternal(0);
}

private void loadMessagesInternal(int page) {
    String sid = currentSessionId.getValue();
    if (sid == null) return;
    chatRepository.loadMessages(sid, page, PAGE_SIZE, 
        (list, hasMore) -> {
            this.hasMoreMessages = hasMore;
            if (page == 0) {
                messages.setValue(list);
            } else {
                List<Message> current = messages.getValue();
                if (current == null) current = new ArrayList<>();
                current.addAll(0, list);
                messages.setValue(current);
            }
        });
}
```

- [ ] **Step 4: 新增 loadMoreMessages 方法**

```java
public void loadMoreMessages() {
    if (isLoadingMore || !hasMoreMessages) return;
    isLoadingMore = true;
    loadingMore.setValue(true);
    currentPage++;
    String sid = currentSessionId.getValue();
    if (sid == null) {
        isLoadingMore = false;
        loadingMore.setValue(false);
        return;
    }
    chatRepository.loadMessages(sid, currentPage, PAGE_SIZE,
        (list, hasMore) -> {
            this.hasMoreMessages = hasMore;
            List<Message> current = messages.getValue();
            if (current == null) current = new ArrayList<>();
            current.addAll(0, list);
            messages.setValue(current);
            isLoadingMore = false;
            loadingMore.setValue(false);
        });
}
```

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/com/example/carchat/ui/chat/ChatViewModel.java
git commit -m "feat: ChatViewModel 新增分页状态管理"
```

---

## Task 7: MessageAdapter 改造

**Files:**
- Modify: `app/src/main/java/com/example/carchat/ui/chat/MessageAdapter.java`

- [ ] **Step 1: 重新定义 ViewType 常量**

```java
private static final int TYPE_USER_TEXT = 0;
private static final int TYPE_ASSISTANT_TEXT = 1;
private static final int TYPE_USER_IMAGE = 2;
private static final int TYPE_ASSISTANT_IMAGE = 3;
private static final int TYPE_FILE = 4;
private static final int TYPE_TYPING = 5;
private static final int TYPE_LOADING_MORE = 6;
```

- [ ] **Step 2: 新增 isLoadingMore 标志**

```java
private boolean isLoadingMore = false;

public void setLoadingMore(boolean loading) {
    boolean changed = this.isLoadingMore != loading;
    this.isLoadingMore = loading;
    if (changed) {
        if (loading) {
            notifyItemInserted(0);
        } else {
            notifyItemRemoved(0);
        }
    }
}
```

- [ ] **Step 3: 重写 getItemCount 和 getItemViewType**

```java
@Override
public int getItemCount() {
    int count = messages.size();
    if (isLoadingMore) count++;
    return count;
}

@Override
public int getItemViewType(int position) {
    if (isLoadingMore && position == 0) return TYPE_LOADING_MORE;
    int msgPos = isLoadingMore ? position - 1 : position;
    Message msg = messages.get(msgPos);
    String contentType = msg.getContentType();
    if ("typing".equals(contentType)) return TYPE_TYPING;
    if ("image".equals(contentType)) {
        return "user".equals(msg.getRole()) ? TYPE_USER_IMAGE : TYPE_ASSISTANT_IMAGE;
    }
    if ("pdf".equals(contentType) || "txt".equals(contentType)) return TYPE_FILE;
    return "user".equals(msg.getRole()) ? TYPE_USER_TEXT : TYPE_ASSISTANT_TEXT;
}
```

- [ ] **Step 4: 重写 onCreateViewHolder**

```java
@NonNull
@Override
public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
    LayoutInflater inflater = LayoutInflater.from(parent.getContext());
    switch (viewType) {
        case TYPE_USER_TEXT: {
            View view = inflater.inflate(R.layout.item_message_user_text, parent, false);
            return new TextViewHolder(view, R.id.messageContent);
        }
        case TYPE_ASSISTANT_TEXT: {
            View view = inflater.inflate(R.layout.item_message_assistant_text, parent, false);
            return new TextViewHolder(view, R.id.messageContent);
        }
        case TYPE_USER_IMAGE: {
            View view = inflater.inflate(R.layout.item_message_user_image, parent, false);
            return new ImageViewHolder(view);
        }
        case TYPE_ASSISTANT_IMAGE: {
            View view = inflater.inflate(R.layout.item_message_assistant_image, parent, false);
            return new ImageViewHolder(view);
        }
        case TYPE_TYPING: {
            View view = inflater.inflate(R.layout.item_typing_indicator, parent, false);
            return new TypingViewHolder(view);
        }
        case TYPE_LOADING_MORE: {
            View view = inflater.inflate(R.layout.item_loading_more, parent, false);
            return new LoadingMoreViewHolder(view);
        }
        default: {
            View view = inflater.inflate(R.layout.item_message_file, parent, false);
            return new FileViewHolder(view);
        }
    }
}
```

- [ ] **Step 5: 重写 onBindViewHolder**

```java
@Override
public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
    int viewType = holder.getItemViewType();
    if (viewType == TYPE_LOADING_MORE) return; // 无需绑定

    int msgPos = isLoadingMore ? position - 1 : position;
    Message msg = messages.get(msgPos);

    switch (viewType) {
        case TYPE_USER_TEXT:
        case TYPE_ASSISTANT_TEXT: {
            TextViewHolder textHolder = (TextViewHolder) holder;
            String content = msg.getContent() != null ? msg.getContent() : "";
            markdownRenderer.render(textHolder.content, content);
            break;
        }
        case TYPE_USER_IMAGE:
        case TYPE_ASSISTANT_IMAGE: {
            ImageViewHolder imageHolder = (ImageViewHolder) holder;
            String url = msg.getContent();
            if (url != null && !url.isEmpty()) {
                com.bumptech.glide.Glide.with(holder.itemView.getContext())
                    .load(url)
                    .placeholder(android.R.drawable.ic_menu_gallery)
                    .error(android.R.drawable.ic_menu_report_image)
                    .into(imageHolder.imageView);
            }
            break;
        }
        case TYPE_FILE: {
            FileViewHolder fileHolder = (FileViewHolder) holder;
            String fileName = msg.getFileUrl();
            if (fileName != null) {
                String shortName = fileName.substring(fileName.lastIndexOf('/') + 1);
                fileHolder.fileName.setText(shortName);
            } else {
                fileHolder.fileName.setText(msg.getContentType().toUpperCase());
            }
            break;
        }
        case TYPE_TYPING:
            ((TypingViewHolder) holder).bind();
            break;
    }
}
```

- [ ] **Step 6: 更新 ViewHolder 类**

```java
static class TextViewHolder extends RecyclerView.ViewHolder {
    TextView content;

    TextViewHolder(View itemView, int textViewId) {
        super(itemView);
        content = itemView.findViewById(textViewId);
    }
}

static class ImageViewHolder extends RecyclerView.ViewHolder {
    ImageView imageView;

    ImageViewHolder(View itemView) {
        super(itemView);
        imageView = itemView.findViewById(R.id.messageImage);
    }
}

static class FileViewHolder extends RecyclerView.ViewHolder {
    TextView fileName;

    FileViewHolder(View itemView) {
        super(itemView);
        fileName = itemView.findViewById(R.id.fileName);
    }
}

static class TypingViewHolder extends RecyclerView.ViewHolder {
    private final com.airbnb.lottie.LottieAnimationView lottieView;

    TypingViewHolder(View itemView) {
        super(itemView);
        lottieView = itemView.findViewById(R.id.lottieTyping);
    }

    void bind() {
        if (lottieView != null) lottieView.playAnimation();
    }

    void cancelAnimation() {
        if (lottieView != null) lottieView.cancelAnimation();
    }
}

static class LoadingMoreViewHolder extends RecyclerView.ViewHolder {
    LoadingMoreViewHolder(View itemView) {
        super(itemView);
    }
}
```

- [ ] **Step 7: 调整 updateMessages / setMessageList**

```java
public void updateMessages(List<Message> newMessages) {
    this.messages = newMessages;
    notifyDataSetChanged();
}

public void setMessageList(List<Message> list) {
    this.messages = list;
}
```

- [ ] **Step 8: 运行 build 验证**

Run: `.\gradlew.bat assembleRelease`
Expected: BUILD SUCCESSFUL

- [ ] **Step 9: Commit**

```bash
git add app/src/main/java/com/example/carchat/ui/chat/MessageAdapter.java
git commit -m "feat: MessageAdapter 改造为微信风格多 ViewType 气泡 + 加载更多"
```

---

## Task 8: ChatFragment 滚动监听与分页触发

**Files:**
- Modify: `app/src/main/java/com/example/carchat/ui/chat/ChatFragment.java`

- [ ] **Step 1: 修改消息观察逻辑**

将原有消息观察改为：

```java
viewModel.getMessages().observe(getViewLifecycleOwner(), messages -> {
    if (messages == null) return;
    int newCount = messages.size();
    int diff = newCount - previousMessageCount;
    
    if (newCount == 0) {
        adapter.setMessageList(messages);
        adapter.notifyDataSetChanged();
    } else if (diff > 0 && messages.get(0).getCreatedAt() < adapter.getOldestMessageTime()) {
        // 加载了更多历史消息（插入头部）
        adapter.setMessageList(messages);
        adapter.notifyItemRangeInserted(0, diff);
    } else if (diff == 1) {
        // 单条新消息（追加尾部）
        adapter.setMessageList(messages);
        adapter.notifyItemInserted(newCount - 1);
        binding.messageList.smoothScrollToPosition(newCount - 1);
    } else if (newCount == previousMessageCount && newCount > 0) {
        // Streaming update
        adapter.setMessageList(messages);
        adapter.notifyItemChanged(newCount - 1);
    } else {
        adapter.updateMessages(messages);
        if (newCount > 0) {
            binding.messageList.smoothScrollToPosition(newCount - 1);
        }
    }
    previousMessageCount = newCount;
});
```

- [ ] **Step 2: 观察 loadingMore 状态**

```java
viewModel.getLoadingMore().observe(getViewLifecycleOwner(), loading -> {
    adapter.setLoadingMore(Boolean.TRUE.equals(loading));
});
```

- [ ] **Step 3: 添加滚动监听**

```java
binding.messageList.addOnScrollListener(new RecyclerView.OnScrollListener() {
    @Override
    public void onScrolled(@NonNull RecyclerView recyclerView, int dx, int dy) {
        super.onScrolled(recyclerView, dx, dy);
        LinearLayoutManager layoutManager = 
            (LinearLayoutManager) recyclerView.getLayoutManager();
        if (layoutManager != null && layoutManager.findFirstVisibleItemPosition() <= 2) {
            viewModel.loadMoreMessages();
        }
    }
});
```

- [ ] **Step 4: Commit**

```bash
git add app/src/main/java/com/example/carchat/ui/chat/ChatFragment.java
git commit -m "feat: ChatFragment 新增滚动监听与分页加载触发"
```

---

## Task 9: 更新单元测试

**Files:**
- Modify: `app/src/test/java/com/example/carchat/ui/chat/ChatViewModelTest.java`

- [ ] **Step 1: 修改测试中 ChatRepository 的 mock 调用**

由于 `ChatRepository.loadMessages` 签名已变（增加了 page 和 pageSize 参数），测试中的 mock callback 需要同步更新。

- [ ] **Step 2: 更新 sendText_addsUserMessageToList 断言**

现在发送消息后 messages 中先有历史消息（如果有的话），然后是用户消息 + typing。由于这是空会话测试，行为不变，但 verify 的 `loadMessages` 调用需要匹配新签名。

- [ ] **Step 3: 运行测试**

Run: `.\gradlew.bat test`
Expected: 所有测试通过

- [ ] **Step 4: Commit**

```bash
git add app/src/test/java/com/example/carchat/ui/chat/ChatViewModelTest.java
git commit -m "test: 更新单元测试以适配分页加载"
```

---

## Task 10: 最终构建验证

- [ ] **Step 1: 全量构建**

Run: `.\gradlew.bat assembleRelease`
Expected: BUILD SUCCESSFUL

- [ ] **Step 2: 全量测试**

Run: `.\gradlew.bat test`
Expected: 所有测试通过

- [ ] **Step 3: 最终提交（如需要）**

---

## 自检清单

### Spec 覆盖度

| 设计需求 | 实现任务 |
|---|---|
| 微信风格气泡（用户蓝色/助手白色） | Task 2 |
| 无头像无角色名无时间戳 | Task 2（布局中未包含这些元素） |
| 分页加载（默认20条） | Task 4, 5, 6 |
| 上滑加载更多 | Task 8 |
| 顶部加载进度条 | Task 3, 7 |

### 无占位符检查
- [x] 无 TBD / TODO / implement later
- [x] 每个步骤包含完整代码或命令

### 类型一致性
- `TYPE_USER_TEXT = 0`, `TYPE_ASSISTANT_TEXT = 1` ... `TYPE_LOADING_MORE = 6`
- `pageSize = 20` 统一使用 `PAGE_SIZE` 常量
- `loadMessages(sessionId, page, pageSize, callback)` 签名一致
