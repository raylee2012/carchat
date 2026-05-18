# 图片全屏预览实现计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task.

**Goal:** 点击聊天中的图片，全屏展示并支持双指缩放

**Architecture:** ImagePreviewActivity (@AndroidEntryPoint) + ImagePreviewViewModel (@HiltViewModel)，通过 messageId 从 Room 读取图片 URL，Glide 加载到 PhotoView，沉浸式全屏显示

**Tech Stack:** PhotoView 2.3.0 (jitpack), Glide, WindowInsetsController (API 31+), Hilt

---

### Task 1: 添加 PhotoView 依赖和 jitpack 仓库

**Files:**
- Modify: `app/build.gradle`
- Modify: `build.gradle` (project-level)

- [ ] **Step 1: 在 project-level build.gradle 添加 jitpack 仓库**

```groovy
// build.gradle (project-level, NOT app/build.gradle)
allprojects {
    repositories {
        // ... 现有内容 ...
        maven { url "https://jitpack.io" }
    }
}
```

如果没有 `allprojects` 块，检查是否使用 `dependencyResolutionManagement`。
如果有 `repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)`，在下方的 `repositories` 中添加。

如果是新版 Gradle 结构，在 `dependencyResolutionManagement.repositories` 中添加：
```groovy
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        // ... 现有内容 ...
        maven { url 'https://jitpack.io' }
    }
}
```

- [ ] **Step 2: 在 app/build.gradle 添加 PhotoView 依赖**

```groovy
dependencies {
    // ... 现有依赖 ...
    implementation 'com.github.chrisbanes:PhotoView:2.3.0'
}
```

- [ ] **Step 3: Sync Gradle 并验证**

Run: `.\gradlew.bat app:dependencies --configuration releaseRuntimeClasspath 2>&1 | Select-String -Pattern "PhotoView"`
Expected: 显示 PhotoView 依赖

---

### Task 2: 在 MessageDao 添加 getMessageById 查询

**Files:**
- Modify: `app/src/main/java/com/example/carchat/data/local/dao/MessageDao.java`

- [ ] **Step 1: 添加查询方法**

在 `MessageDao.java` 中添加：

```java
@Query("SELECT * FROM messages WHERE id = :id LIMIT 1")
LiveData<MessageEntity> getMessageById(String id);
```

同步查询版本（用于后台线程）：

```java
@Query("SELECT id, sessionId, role, contentType, content, fileUrl, createdAt " +
    "FROM messages WHERE id = :id LIMIT 1")
MessageEntity getMessageByIdSync(String id);
```

注意：content 字段不用 substr 截断，因为图片需要完整的 base64 数据。

---

### Task 3: 在 ChatRepository 添加 getMessageById 方法

**Files:**
- Modify: `app/src/main/java/com/example/carchat/data/repository/ChatRepository.java`

- [ ] **Step 1: 添加回调接口**

在 ChatRepository 的 `MessageListCallback` 之后添加：

```java
public interface SingleMessageCallback {
    void onLoaded(Message message);
    void onError(String error);
}
```

- [ ] **Step 2: 添加 getMessageById 方法**

```java
public void getMessageById(String messageId, SingleMessageCallback callback) {
    executor.execute(() -> {
        MessageEntity entity = messageDao.getMessageByIdSync(messageId);
        if (entity != null) {
            Message msg = new Message(
                entity.getId(), entity.getSessionId(), entity.getRole(),
                entity.getContentType(), entity.getContent(),
                entity.getFileUrl(), entity.getCreatedAt()
            );
            mainHandler.post(() -> callback.onLoaded(msg));
        } else {
            mainHandler.post(() -> callback.onError("消息未找到"));
        }
    });
}
```

---

### Task 4: 创建 ic_close.xml 关闭图标

**Files:**
- Create: `app/src/main/res/drawable/ic_close.xml`

- [ ] **Step 1: 创建 X 图标**

```xml
<?xml version="1.0" encoding="utf-8"?>
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="24dp"
    android:height="24dp"
    android:viewportWidth="24"
    android:viewportHeight="24">
    <path
        android:fillColor="#FFFFFF"
        android:pathData="M19,6.41L17.59,5 12,10.59 6.41,5 5,6.41 10.59,12 5,17.59 6.41,19 12,13.41 17.59,19 19,17.59 13.41,12z" />
</vector>
```

---

### Task 5: 创建 activity_image_preview.xml 布局

**Files:**
- Create: `app/src/main/res/layout/activity_image_preview.xml`

- [ ] **Step 1: 创建全屏预览布局**

```xml
<?xml version="1.0" encoding="utf-8"?>
<FrameLayout xmlns:android="http://schemas.android.com/apk/res/android"
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    android:background="#FF000000">

    <com.github.chrisbanes.photoview.PhotoView
        android:id="@+id/photoView"
        android:layout_width="match_parent"
        android:layout_height="match_parent"
        android:scaleType="fitCenter" />

    <ImageButton
        android:id="@+id/btnClose"
        android:layout_width="36dp"
        android:layout_height="36dp"
        android:layout_marginStart="16dp"
        android:layout_marginTop="16dp"
        android:background="@drawable/ic_circle_bg"
        android:src="@drawable/ic_close"
        android:scaleType="center"
        android:contentDescription="关闭"
        app:tint="#FFFFFF" />

    <ProgressBar
        android:id="@+id/loadingIndicator"
        style="?android:attr/progressBarStyleLarge"
        android:layout_width="wrap_content"
        android:layout_height="wrap_content"
        android:layout_gravity="center" />
</FrameLayout>
```

- [ ] **Step 2: 创建圆形背景 drawable**

Create: `app/src/main/res/drawable/ic_circle_bg.xml`

```xml
<?xml version="1.0" encoding="utf-8"?>
<shape xmlns:android="http://schemas.android.com/apk/res/android"
    android:shape="oval">
    <solid android:color="#80000000" />
</shape>
```

---

### Task 6: 创建 ImagePreviewViewModel

**Files:**
- Create: `app/src/main/java/com/example/carchat/ui/preview/ImagePreviewViewModel.java`

- [ ] **Step 1: 创建 ViewModel**

```java
package com.example.carchat.ui.preview;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.carchat.data.repository.ChatRepository;
import com.example.carchat.domain.model.Message;

import javax.inject.Inject;

import dagger.hilt.android.lifecycle.HiltViewModel;

@HiltViewModel
public class ImagePreviewViewModel extends ViewModel {

    private final ChatRepository chatRepository;
    private final MutableLiveData<String> imageUrl = new MutableLiveData<>();
    private final MutableLiveData<Boolean> loading = new MutableLiveData<>(true);
    private final MutableLiveData<String> error = new MutableLiveData<>();

    @Inject
    public ImagePreviewViewModel(ChatRepository chatRepository) {
        this.chatRepository = chatRepository;
    }

    public void loadMessage(String messageId) {
        loading.setValue(true);
        chatRepository.getMessageById(messageId, new ChatRepository.SingleMessageCallback() {
            @Override
            public void onLoaded(Message message) {
                if ("image".equals(message.getContentType())) {
                    imageUrl.setValue(message.getContent());
                } else {
                    error.setValue("消息不是图片类型");
                }
                loading.setValue(false);
            }

            @Override
            public void onError(String err) {
                error.setValue(err);
                loading.setValue(false);
            }
        });
    }

    public LiveData<String> getImageUrl() { return imageUrl; }
    public LiveData<Boolean> getLoading() { return loading; }
    public LiveData<String> getError() { return error; }
}
```

---

### Task 7: 创建 ImagePreviewActivity

**Files:**
- Create: `app/src/main/java/com/example/carchat/ui/preview/ImagePreviewActivity.java`

- [ ] **Step 1: 创建 Activity**

```java
package com.example.carchat.ui.preview;

import android.os.Bundle;
import android.view.View;
import android.view.WindowInsetsController;
import android.widget.ImageButton;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.example.carchat.R;
import com.github.chrisbanes.photoview.PhotoView;

import dagger.hilt.android.AndroidEntryPoint;

@AndroidEntryPoint
public class ImagePreviewActivity extends AppCompatActivity {

    public static final String EXTRA_MESSAGE_ID = "messageId";

    private ImagePreviewViewModel viewModel;
    private PhotoView photoView;
    private ProgressBar loadingIndicator;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_image_preview);

        photoView = findViewById(R.id.photoView);
        loadingIndicator = findViewById(R.id.loadingIndicator);
        ImageButton btnClose = findViewById(R.id.btnClose);

        setupImmersiveMode();

        viewModel = new ViewModelProvider(this).get(ImagePreviewViewModel.class);

        btnClose.setOnClickListener(v -> finish());
        photoView.setOnClickListener(v -> finish());

        String messageId = getIntent().getStringExtra(EXTRA_MESSAGE_ID);
        if (messageId == null || messageId.isEmpty()) {
            Toast.makeText(this, "图片加载失败", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        viewModel.loadMessage(messageId);

        viewModel.getImageUrl().observe(this, url -> {
            if (url != null && !url.isEmpty()) {
                Glide.with(this)
                    .load(url)
                    .diskCacheStrategy(DiskCacheStrategy.NONE)
                    .skipMemoryCache(true)
                    .into(photoView);
            }
        });

        viewModel.getLoading().observe(this, loading -> {
            loadingIndicator.setVisibility(loading ? View.VISIBLE : View.GONE);
        });

        viewModel.getError().observe(this, err -> {
            if (err != null) {
                Toast.makeText(this, err, Toast.LENGTH_SHORT).show();
                finish();
            }
        });
    }

    private void setupImmersiveMode() {
        getWindow().setDecorFitsSystemWindows(false);
        WindowInsetsController controller = getWindow().getInsetsController();
        if (controller != null) {
            controller.hide(android.view.WindowInsets.Type.statusBars()
                | android.view.WindowInsets.Type.navigationBars());
            controller.setSystemBarsBehavior(
                WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
        }
    }

    @Override
    public void finish() {
        super.finish();
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
    }
}
```

- [ ] **Step 2: 在 AndroidManifest.xml 注册 Activity**

在 `<application>` 内添加：

```xml
<activity
    android:name=".ui.preview.ImagePreviewActivity"
    android:theme="@style/Theme.CarChat"
    android:configChanges="orientation|screenSize" />
```

---

### Task 8: 在 MessageAdapter 添加图片点击回调

**Files:**
- Modify: `app/src/main/java/com/example/carchat/ui/chat/MessageAdapter.java`

- [ ] **Step 1: 添加 OnImageClickListener 接口**

在 `MessageAdapter` 类内部添加：

```java
public interface OnImageClickListener {
    void onImageClick(String messageId, String sessionId);
}

private OnImageClickListener imageClickListener;

public void setOnImageClickListener(OnImageClickListener listener) {
    this.imageClickListener = listener;
}
```

- [ ] **Step 2: 在 ImageViewHolder 绑定点击事件**

在 `onBindViewHolder` 的 `TYPE_USER_IMAGE` 和 `TYPE_ASSISTANT_IMAGE` 分支中，添加点击监听：

```java
case TYPE_USER_IMAGE:
case TYPE_ASSISTANT_IMAGE: {
    ImageViewHolder imageHolder = (ImageViewHolder) holder;
    String url = msg.getContent();
    if (url != null && !url.isEmpty()) {
        Glide.with(holder.itemView.getContext())
            .load(url)
            .placeholder(android.R.drawable.ic_menu_gallery)
            .error(android.R.drawable.ic_menu_report_image)
            .into(imageHolder.imageView);
    }
    // 添加图片点击预览
    String messageId = msg.getId();
    String sessionId = msg.getSessionId();
    holder.itemView.setOnClickListener(v -> {
        if (imageClickListener != null) {
            imageClickListener.onImageClick(messageId, sessionId);
        }
    });
    break;
}
```

注意：`holder.itemView` 是 ConstraintLayout 根布局，点击整个卡片区域触发预览。

---

### Task 9: 在 ChatFragment 实现图片点击处理

**Files:**
- Modify: `app/src/main/java/com/example/carchat/ui/chat/ChatFragment.java`

- [ ] **Step 1: 在消息列表初始化后设置图片点击监听器**

在 `ChatFragment` 中创建消息列表和 adapter 的相关代码后，添加：

```java
// 在 ChatFragment 中，现有 adapter 创建代码后
adapter.setOnImageClickListener((messageId, sessionId) -> {
    Intent intent = new Intent(requireContext(), ImagePreviewActivity.class);
    intent.putExtra(ImagePreviewActivity.EXTRA_MESSAGE_ID, messageId);
    startActivity(intent);
    requireActivity().overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
});
```

确保导入：
```java
import com.example.carchat.ui.preview.ImagePreviewActivity;
```

---

### Task 10: 编译验证

- [ ] **Step 1: 运行 assembleRelease**

Run: `.\gradlew.bat assembleRelease 2>&1 | Select-String -Pattern "BUILD"`

Expected: `BUILD SUCCESSFUL`

- [ ] **Step 2: 如果编译失败，根据错误信息修复**

常见问题：
- `ic_circle_bg.xml` 中的 `@color/white` 不存在 → 使用 `#FFFFFF` 或项目中已有的颜色资源
- `PhotoView` 类引用错误 → 检查 import 路径是否正确
- `WindowInsetsController` API 使用错误 → minSdk 31 可直接使用

---

### Task 11: 提交代码

- [ ] **Step 1: 提交所有变更**

```bash
git add -A
git commit -m "添加图片全屏预览功能：点击图片全屏展示，支持双指缩放"
```
