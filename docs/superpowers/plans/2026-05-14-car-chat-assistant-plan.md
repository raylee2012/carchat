# 车机对话助手实现计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task.

**目标：** 基于 Android 12 + Java + MVVM，实现一个车载对话助手 App，集成 Ark Responses API

**架构：** 单模块 MVVM，UI / Domain / Data 三层，Hilt 依赖注入，Navigation 管理页面

**技术栈：** Java, Android 12 (API 31), Room, OkHttp, Glide, Markwon, Hilt, Navigation Component, EncryptedSharedPreferences

---

## Phase 0: 前置准备

### Task 0-1: 创建 Android 项目

**文件：**
- 创建: `app/build.gradle.kts`
- 创建: `settings.gradle.kts`
- 创建: `build.gradle.kts`（项目级）
- 创建: `gradle.properties`
- 创建: `local.properties`
- 创建: `app/src/main/AndroidManifest.xml`
- 创建: `app/proguard-rules.pro`

**步骤：**

- [ ] **Step 1: 创建项目级 build.gradle.kts**

在 `build.gradle.kts` 写入：

```kotlin
plugins {
    id("com.android.application") version "8.2.0" apply false
    id("com.google.dagger.hilt.android") version "2.50" apply false
}
```

- [ ] **Step 2: 创建 settings.gradle.kts**

```kotlin
pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolution {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}
rootProject.name = "CarChat"
include(":app")
```

- [ ] **Step 3: 创建 app/build.gradle.kts**

```kotlin
plugins {
    id("com.android.application")
    id("com.google.dagger.hilt.android")
}

android {
    namespace = "com.example.carchat"
    compileSdk = 33

    defaultConfig {
        applicationId = "com.example.carchat"
        minSdk = 31
        targetSdk = 33
        versionCode = 1
        versionName = "1.0"
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures {
        viewBinding = true
    }
}

dependencies {
    // Room
    implementation("androidx.room:room-runtime:2.6.1")
    implementation("androidx.room:room-common:2.6.1")
    annotationProcessor("androidx.room:room-compiler:2.6.1")

    // OkHttp
    implementation("com.squareup.okhttp3:okhttp:4.12.0")

    // Glide
    implementation("com.github.bumptech.glide:glide:4.16.0")
    annotationProcessor("com.github.bumptech.glide:compiler:4.16.0")

    // Markwon
    implementation("io.noties.markwon:core:4.6.2")
    implementation("io.noties.markwon:image-glide:4.6.2")
    implementation("io.noties.markwon:ext-strikethrough:4.6.2")
    implementation("io.noties.markwon:ext-tables:4.6.2")
    implementation("io.noties.markwon:syntax-highlight:4.6.2")

    // Navigation
    implementation("androidx.navigation:navigation-fragment:2.7.6")
    implementation("androidx.navigation:navigation-ui:2.7.6")

    // Hilt
    implementation("com.google.dagger:hilt-android:2.50")
    annotationProcessor("com.google.dagger:hilt-android-compiler:2.50")

    // AndroidX
    implementation("androidx.core:core:1.12.0")
    implementation("androidx.appcompat:appcompat:1.6.1")
    implementation("com.google.android.material:material:1.11.0")
    implementation("androidx.constraintlayout:constraintlayout:2.1.4")
    implementation("androidx.lifecycle:lifecycle-viewmodel:2.7.0")
    implementation("androidx.lifecycle:lifecycle-livedata:2.7.0")
    implementation("androidx.drawerlayout:drawerlayout:1.2.0")
    implementation("androidx.security:security-crypto:1.1.0-alpha06")

    // Testing
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.mockito:mockito-core:5.8.0")
}
```

- [ ] **Step 4: 创建 AndroidManifest.xml**

```xml
<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:tools="http://schemas.android.com/tools">

    <uses-permission android:name="android.permission.INTERNET" />
    <uses-permission android:name="android.permission.READ_EXTERNAL_STORAGE"
        android:maxSdkVersion="32" />

    <application
        android:name=".CarChatApp"
        android:allowBackup="true"
        android:icon="@mipmap/ic_launcher"
        android:label="@string/app_name"
        android:supportsRtl="true"
        android:theme="@style/Theme.CarChat"
        android:exported="true">

        <activity
            android:name=".ui.MainActivity"
            android:exported="true"
            android:configChanges="orientation|screenSize" />
    </application>
</manifest>
```

- [ ] **Step 5: 创建 CarChatApp 和 resources**

创建 `app/src/main/java/com/example/carchat/CarChatApp.java`:

```java
package com.example.carchat;

import android.app.Application;
import dagger.hilt.android.HiltAndroidApp;

@HiltAndroidApp
public class CarChatApp extends Application {
}
```

创建 `app/src/main/res/values/strings.xml`:

```xml
<resources>
    <string name="app_name">车机助手</string>
</resources>
```

创建 `app/src/main/res/values/themes.xml`:

```xml
<resources>
    <style name="Theme.CarChat" parent="Theme.MaterialComponents.DayNight.NoActionBar">
        <item name="colorPrimary">@color/primary</item>
        <item name="colorOnPrimary">@color/on_primary</item>
    </style>
</resources>
```

创建 `app/src/main/res/values/colors.xml`:

```xml
<resources>
    <color name="primary">#1976D2</color>
    <color name="on_primary">#FFFFFF</color>
    <color name="background">#F5F5F5</color>
    <color name="bubble_user">#1976D2</color>
    <color name="bubble_assistant">#FFFFFF</color>
    <color name="text_primary">#212121</color>
    <color name="text_secondary">#757575</color>
    <color name="error">#D32F2F</color>
</resources>
```

---

## Phase 1: Room 实体定义

### Task 1-1: SessionEntity

**文件：**
- 创建: `app/src/main/java/com/example/carchat/data/local/entity/SessionEntity.java`
- 创建: `app/src/main/java/com/example/carchat/data/local/entity/MessageEntity.java`

- [ ] **Step 1: 创建 SessionEntity**

```java
package com.example.carchat.data.local.entity;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;
import java.util.UUID;

@Entity(tableName = "sessions")
public class SessionEntity {
    @PrimaryKey @NonNull
    private String id;
    private String title;
    private long createdAt;
    private long updatedAt;

    public SessionEntity() {
        this.id = UUID.randomUUID().toString();
    }

    public SessionEntity(String title) {
        this.id = UUID.randomUUID().toString();
        this.title = title;
        this.createdAt = System.currentTimeMillis();
        this.updatedAt = this.createdAt;
    }

    @NonNull
    public String getId() { return id; }
    public void setId(@NonNull String id) { this.id = id; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public long getCreatedAt() { return createdAt; }
    public void setCreatedAt(long createdAt) { this.createdAt = createdAt; }
    public long getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(long updatedAt) { this.updatedAt = updatedAt; }
}
```

- [ ] **Step 2: 创建 MessageEntity**

```java
package com.example.carchat.data.local.entity;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;
import java.util.UUID;

@Entity(
    tableName = "messages",
    foreignKeys = @ForeignKey(
        entity = SessionEntity.class,
        parentColumns = "id",
        childColumns = "sessionId",
        onDelete = ForeignKey.CASCADE
    ),
    indices = @Index("sessionId")
)
public class MessageEntity {
    @PrimaryKey @NonNull
    private String id;
    private String sessionId;
    private String role;         // "user" | "assistant" | "system"
    private String contentType;  // "text" | "image" | "pdf" | "txt"
    private String content;
    private String fileUrl;
    private long createdAt;

    public MessageEntity() {
        this.id = UUID.randomUUID().toString();
    }

    public MessageEntity(String sessionId, String role, String contentType,
                         String content, String fileUrl) {
        this.id = UUID.randomUUID().toString();
        this.sessionId = sessionId;
        this.role = role;
        this.contentType = contentType;
        this.content = content;
        this.fileUrl = fileUrl;
        this.createdAt = System.currentTimeMillis();
    }

    @NonNull public String getId() { return id; }
    public void setId(@NonNull String id) { this.id = id; }
    public String getSessionId() { return sessionId; }
    public void setSessionId(String sessionId) { this.sessionId = sessionId; }
    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }
    public String getContentType() { return contentType; }
    public void setContentType(String contentType) { this.contentType = contentType; }
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
    public String getFileUrl() { return fileUrl; }
    public void setFileUrl(String fileUrl) { this.fileUrl = fileUrl; }
    public long getCreatedAt() { return createdAt; }
    public void setCreatedAt(long createdAt) { this.createdAt = createdAt; }
}
```

- [ ] **Step 3: 验证编译**

执行：`./gradlew :app:compileDebugJavaWithJavac`（或在 Android Studio 中点击 Build）

---

## Phase 2: Room DAO

### Task 2-1: SessionDao

**文件：**
- 创建: `app/src/main/java/com/example/carchat/data/local/dao/SessionDao.java`
- 创建: `app/src/main/java/com/example/carchat/data/local/dao/MessageDao.java`
- 创建: `app/src/main/java/com/example/carchat/data/local/AppDatabase.java`

- [ ] **Step 1: 创建 SessionDao**

```java
package com.example.carchat.data.local.dao;

import androidx.lifecycle.LiveData;
import androidx.room.*;
import com.example.carchat.data.local.entity.SessionEntity;
import java.util.List;

@Dao
public interface SessionDao {
    @Query("SELECT * FROM sessions ORDER BY updatedAt DESC")
    LiveData<List<SessionEntity>> getAllSessions();

    @Query("SELECT * FROM sessions WHERE id = :id LIMIT 1")
    LiveData<SessionEntity> getSessionById(String id);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertSession(SessionEntity session);

    @Update
    void updateSession(SessionEntity session);

    @Delete
    void deleteSession(SessionEntity session);

    @Query("DELETE FROM sessions WHERE id = :id")
    void deleteSessionById(String id);

    @Query("SELECT * FROM sessions ORDER BY updatedAt DESC LIMIT 1")
    LiveData<SessionEntity> getLatestSession();
}
```

- [ ] **Step 2: 创建 MessageDao**

```java
package com.example.carchat.data.local.dao;

import androidx.lifecycle.LiveData;
import androidx.room.*;
import com.example.carchat.data.local.entity.MessageEntity;
import java.util.List;

@Dao
public interface MessageDao {
    @Query("SELECT * FROM messages WHERE sessionId = :sessionId ORDER BY createdAt ASC")
    LiveData<List<MessageEntity>> getMessagesBySessionId(String sessionId);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertMessage(MessageEntity message);

    @Query("DELETE FROM messages WHERE sessionId = :sessionId")
    void deleteMessagesBySessionId(String sessionId);

    @Query("SELECT COUNT(*) FROM messages WHERE sessionId = :sessionId")
    LiveData<Integer> getMessageCount(String sessionId);
}
```

- [ ] **Step 3: 创建 AppDatabase**

```java
package com.example.carchat.data.local;

import android.content.Context;
import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;
import com.example.carchat.data.local.dao.MessageDao;
import com.example.carchat.data.local.dao.SessionDao;
import com.example.carchat.data.local.entity.MessageEntity;
import com.example.carchat.data.local.entity.SessionEntity;

@Database(entities = {SessionEntity.class, MessageEntity.class}, version = 1, exportSchema = false)
public abstract class AppDatabase extends RoomDatabase {
    private static volatile AppDatabase INSTANCE;

    public abstract SessionDao sessionDao();
    public abstract MessageDao messageDao();

    public static AppDatabase getInstance(Context context) {
        if (INSTANCE == null) {
            synchronized (AppDatabase.class) {
                if (INSTANCE == null) {
                    INSTANCE = Room.databaseBuilder(
                        context.getApplicationContext(),
                        AppDatabase.class,
                        "carchat_db"
                    ).build();
                }
            }
        }
        return INSTANCE;
    }
}
```

- [ ] **Step 4: 编译验证**

`./gradlew :app:compileDebugJavaWithJavac`

---

## Phase 3: Ark API DTO

### Task 3-1: 请求/响应 POJO

**文件：**
- 创建: `app/src/main/java/com/example/carchat/data/remote/dto/ChatRequest.java`
- 创建: `app/src/main/java/com/example/carchat/data/remote/dto/ChatResponse.java`

- [ ] **Step 1: 创建 ChatRequest**

```java
package com.example.carchat.data.remote.dto;

import com.google.gson.annotations.SerializedName;
import java.util.List;
import java.util.Map;

public class ChatRequest {
    private String model;
    private List<Map<String, Object>> input;
    private List<Tool> tools;
    private boolean stream;

    public static class Tool {
        @SerializedName("type")
        private String type;

        public Tool(String type) { this.type = type; }
        public String getType() { return type; }
    }

    public ChatRequest(String model, List<Map<String, Object>> input,
                       boolean webSearch, boolean stream) {
        this.model = model;
        this.input = input;
        this.stream = stream;
        if (webSearch) {
            this.tools = List.of(new Tool("web_search"));
        }
    }

    // getters
    public String getModel() { return model; }
    public List<Map<String, Object>> getInput() { return input; }
    public List<Tool> getTools() { return tools; }
    public boolean isStream() { return stream; }
}
```

- [ ] **Step 2: 创建 ChatResponse**

```java
package com.example.carchat.data.remote.dto;

import com.google.gson.annotations.SerializedName;
import java.util.List;

public class ChatResponse {
    private String id;
    private String model;
    private long created;
    private String object;
    private List<Choice> choices;

    public static class Choice {
        private int index;
        private Delta delta;
        @SerializedName("finish_reason")
        private String finishReason;

        public int getIndex() { return index; }
        public Delta getDelta() { return delta; }
        public String getFinishReason() { return finishReason; }
    }

    public static class Delta {
        private String content;
        private String role;

        public String getContent() { return content; }
        public String getRole() { return role; }
    }

    public String getId() { return id; }
    public String getModel() { return model; }
    public long getCreated() { return created; }
    public String getObject() { return object; }
    public List<Choice> getChoices() { return choices; }
}
```

- [ ] **Step 3: 添加 Gson 依赖到 build.gradle.kts**

在 `app/build.gradle.kts` 的 dependencies 中添加：

```kotlin
implementation("com.google.code.gson:gson:2.10.1")
```

---

## Phase 4: Domain 模型 + UseCase 接口

### Task 4-1: Domain 模型

**文件：**
- 创建: `app/src/main/java/com/example/carchat/domain/model/Message.java`
- 创建: `app/src/main/java/com/example/carchat/domain/model/Session.java`
- 创建: `app/src/main/java/com/example/carchat/domain/model/FileInput.java`

- [ ] **Step 1: 创建 Message**

```java
package com.example.carchat.domain.model;

public class Message {
    private String id;
    private String sessionId;
    private String role;         // "user" | "assistant"
    private String contentType;  // "text" | "image" | "pdf" | "txt"
    private String content;
    private String fileUrl;
    private long createdAt;
    private boolean isError;
    private boolean isStreaming;

    public Message(String id, String sessionId, String role, String contentType,
                   String content, String fileUrl, long createdAt) {
        this.id = id;
        this.sessionId = sessionId;
        this.role = role;
        this.contentType = contentType;
        this.content = content;
        this.fileUrl = fileUrl;
        this.createdAt = createdAt;
    }

    // getters & setters
    public String getId() { return id; }
    public String getSessionId() { return sessionId; }
    public String getRole() { return role; }
    public String getContentType() { return contentType; }
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
    public String getFileUrl() { return fileUrl; }
    public long getCreatedAt() { return createdAt; }
    public boolean isError() { return isError; }
    public void setError(boolean error) { isError = error; }
    public boolean isStreaming() { return isStreaming; }
    public void setStreaming(boolean streaming) { isStreaming = streaming; }
}
```

- [ ] **Step 2: 创建 Session**

```java
package com.example.carchat.domain.model;

public class Session {
    private String id;
    private String title;
    private long createdAt;
    private long updatedAt;

    public Session(String id, String title, long createdAt, long updatedAt) {
        this.id = id;
        this.title = title;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public String getId() { return id; }
    public String getTitle() { return title; }
    public long getCreatedAt() { return createdAt; }
    public long getUpdatedAt() { return updatedAt; }
}
```

- [ ] **Step 3: 创建 FileInput**

```java
package com.example.carchat.domain.model;

import android.net.Uri;

public abstract class FileInput {
    private final Uri uri;
    private final String mimeType;

    public FileInput(Uri uri, String mimeType) {
        this.uri = uri;
        this.mimeType = mimeType;
    }

    public Uri getUri() { return uri; }
    public String getMimeType() { return mimeType; }

    public static class ImageFile extends FileInput {
        private final String base64;

        public ImageFile(Uri uri, String base64) {
            super(uri, "image/*");
            this.base64 = base64;
        }

        public String getBase64() { return base64; }
    }

    public static class TxtFile extends FileInput {
        private final String text;

        public TxtFile(Uri uri, String text) {
            super(uri, "text/plain");
            this.text = text;
        }

        public String getText() { return text; }
    }

    public static class PdfFile extends FileInput {
        private final String text;

        public PdfFile(Uri uri, String text) {
            super(uri, "application/pdf");
            this.text = text;
        }

        public String getText() { return text; }
    }
}
```

### Task 4-2: UseCase 接口

**文件：**
- 创建: `app/src/main/java/com/example/carchat/domain/usecase/SendMessageUseCase.java`
- 创建: `app/src/main/java/com/example/carchat/domain/usecase/GetSessionsUseCase.java`
- 创建: `app/src/main/java/com/example/carchat/domain/usecase/DeleteSessionUseCase.java`

- [ ] **Step 1: SendMessageUseCase**

```java
package com.example.carchat.domain.usecase;

import androidx.lifecycle.LiveData;
import com.example.carchat.domain.model.Message;

public interface SendMessageUseCase {
    void execute(String sessionId, String text, boolean webSearch,
                 SendCallback callback);

    interface SendCallback {
        void onStreamContent(String delta);
        void onComplete(Message fullMessage);
        void onError(String error);
    }
}
```

- [ ] **Step 2: GetSessionsUseCase**

```java
package com.example.carchat.domain.usecase;

import androidx.lifecycle.LiveData;
import com.example.carchat.domain.model.Session;
import java.util.List;

public interface GetSessionsUseCase {
    LiveData<List<Session>> execute();
}
```

- [ ] **Step 3: DeleteSessionUseCase**

```java
package com.example.carchat.domain.usecase;

public interface DeleteSessionUseCase {
    void execute(String sessionId);
}
```

---

## Phase 5: OkHttp SSE 解析

### Task 5-1: ArkApiService

**文件：**
- 创建: `app/src/main/java/com/example/carchat/data/remote/ArkApiService.java`

- [ ] **Step 1: 创建 ArkApiService 接口**

```java
package com.example.carchat.data.remote;

import com.example.carchat.data.remote.dto.ChatRequest;
import com.example.carchat.data.remote.dto.ChatResponse;
import okhttp3.*;

public class ArkApiService {
    private static final String BASE_URL = "https://ark.cn-beijing.volces.com/api/v3";
    private final OkHttpClient client;
    private String apiKey;

    public ArkApiService(String apiKey) {
        this.apiKey = apiKey;
        this.client = new OkHttpClient.Builder()
            .connectTimeout(30, java.util.concurrent.TimeUnit.SECONDS)
            .readTimeout(60, java.util.concurrent.TimeUnit.SECONDS)
            .build();
    }

    public void setApiKey(String apiKey) {
        this.apiKey = apiKey;
    }

    public void streamChat(ChatRequest request, StreamCallback callback) {
        String json = new com.google.gson.Gson().toJson(request);
        RequestBody body = RequestBody.create(json, MediaType.parse("application/json"));
        Request httpRequest = new Request.Builder()
            .url(BASE_URL + "/responses")
            .addHeader("Authorization", "Bearer " + apiKey)
            .addHeader("Content-Type", "application/json")
            .post(body)
            .build();

        client.newCall(httpRequest).enqueue(new Callback() {
            @Override
            public void onFailure(Call call, java.io.IOException e) {
                callback.onError(e.getMessage());
            }

            @Override
            public void onResponse(Call call, Response response) {
                if (!response.isSuccessful()) {
                    callback.onError("HTTP " + response.code());
                    return;
                }
                try (okio.BufferedSource source = response.body().source()) {
                    String line;
                    while ((line = source.readUtf8Line()) != null) {
                        if (line.startsWith("data: ")) {
                            String data = line.substring(6);
                            if ("[DONE]".equals(data)) {
                                callback.onComplete();
                                return;
                            }
                            callback.onChunk(data);
                        }
                    }
                } catch (java.io.IOException e) {
                    callback.onError(e.getMessage());
                }
            }
        });
    }

    public interface StreamCallback {
        void onChunk(String jsonData);
        void onComplete();
        void onError(String error);
    }
}
```

---

## Phase 6: ChatRepository

### Task 6-1: ChatRepository

**文件：**
- 创建: `app/src/main/java/com/example/carchat/data/repository/ChatRepository.java`

- [ ] **Step 1: 创建 ChatRepository**

```java
package com.example.carchat.data.repository;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.Transformations;
import com.example.carchat.data.local.dao.MessageDao;
import com.example.carchat.data.local.entity.MessageEntity;
import com.example.carchat.data.remote.ArkApiService;
import com.example.carchat.data.remote.dto.ChatRequest;
import com.example.carchat.domain.model.Message;
import com.example.carchat.domain.usecase.SendMessageUseCase;
import com.google.gson.Gson;
import java.util.*;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import android.os.Handler;
import android.os.Looper;

public class ChatRepository {
    private final MessageDao messageDao;
    private final ArkApiService apiService;
    private final Gson gson = new Gson();
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    public ChatRepository(MessageDao messageDao, ArkApiService apiService) {
        this.messageDao = messageDao;
        this.apiService = apiService;
    }

    public LiveData<List<Message>> getMessages(String sessionId) {
        return Transformations.map(
            messageDao.getMessagesBySessionId(sessionId),
            entities -> {
                List<Message> messages = new ArrayList<>();
                for (MessageEntity e : entities) {
                    messages.add(new Message(
                        e.getId(), e.getSessionId(), e.getRole(),
                        e.getContentType(), e.getContent(),
                        e.getFileUrl(), e.getCreatedAt()
                    ));
                }
                return messages;
            }
        );
    }

    public void sendMessage(String sessionId, String userText,
                            boolean webSearch, SendMessageUseCase.SendCallback callback) {
        executor.execute(() -> {
            // 1. 保存用户消息
            MessageEntity userMsg = new MessageEntity(
                sessionId, "user", "text", userText, null);
            messageDao.insertMessage(userMsg);

            // 2. 构建 API 请求
            List<Map<String, Object>> messages = new ArrayList<>();
            Map<String, Object> msg = new HashMap<>();
            msg.put("role", "user");
            msg.put("content", userText);
            messages.add(msg);

            ChatRequest request = new ChatRequest(
                "doubao-seed-2-0-mini-260428",
                messages, webSearch, true
            );

            // 3. 创建占位助手消息
            MessageEntity assistantMsg = new MessageEntity(
                sessionId, "assistant", "text", "", null);
            messageDao.insertMessage(assistantMsg);
            Message domainMsg = new Message(
                assistantMsg.getId(), sessionId, "assistant", "text",
                "", null, assistantMsg.getCreatedAt());
            domainMsg.setStreaming(true);

            // 4. 流式调用 API
            StringBuilder fullContent = new StringBuilder();
            apiService.streamChat(request, new ArkApiService.StreamCallback() {
                @Override
                public void onChunk(String jsonData) {
                    try {
                        com.example.carchat.data.remote.dto.ChatResponse resp =
                            gson.fromJson(jsonData, com.example.carchat.data.remote.dto.ChatResponse.class);
                        if (resp.getChoices() != null && !resp.getChoices().isEmpty()) {
                            String delta = resp.getChoices().get(0).getDelta().getContent();
                            if (delta != null) {
                                fullContent.append(delta);
                                mainHandler.post(() -> callback.onStreamContent(delta));
                            }
                        }
                    } catch (Exception ignored) {}
                }

                @Override
                public void onComplete() {
                    // 更新本地消息内容
                    MessageEntity updated = new MessageEntity(
                        assistantMsg.getId(), sessionId, "assistant", "text",
                        fullContent.toString(), null);
                    updated.setCreatedAt(assistantMsg.getCreatedAt());
                    messageDao.insertMessage(updated);
                    domainMsg.setContent(fullContent.toString());
                    domainMsg.setStreaming(false);
                    mainHandler.post(() -> callback.onComplete(domainMsg));
                }

                @Override
                public void onError(String error) {
                    mainHandler.post(() -> callback.onError(error));
                }
            });
        });
    }
}
```

---

## Phase 7: SessionRepository

### Task 7-1: SessionRepository

**文件：**
- 创建: `app/src/main/java/com/example/carchat/data/repository/SessionRepository.java`

- [ ] **Step 1: 创建 SessionRepository**

```java
package com.example.carchat.data.repository;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.Transformations;
import com.example.carchat.data.local.dao.SessionDao;
import com.example.carchat.data.local.entity.SessionEntity;
import com.example.carchat.domain.model.Session;
import java.util.*;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class SessionRepository {
    private final SessionDao sessionDao;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    public SessionRepository(SessionDao sessionDao) {
        this.sessionDao = sessionDao;
    }

    public LiveData<List<Session>> getAllSessions() {
        return Transformations.map(sessionDao.getAllSessions(), entities -> {
            List<Session> sessions = new ArrayList<>();
            for (SessionEntity e : entities) {
                sessions.add(new Session(
                    e.getId(), e.getTitle(),
                    e.getCreatedAt(), e.getUpdatedAt()
                ));
            }
            return sessions;
        });
    }

    public void createSession(String title, SessionCallback callback) {
        executor.execute(() -> {
            SessionEntity entity = new SessionEntity(title);
            sessionDao.insertSession(entity);
            if (callback != null) {
                callback.onCreated(entity.getId());
            }
        });
    }

    public void deleteSession(String id) {
        executor.execute(() -> sessionDao.deleteSessionById(id));
    }

    public LiveData<Session> getLatestSession() {
        return Transformations.map(sessionDao.getLatestSession(), entity -> {
            if (entity == null) return null;
            return new Session(
                entity.getId(), entity.getTitle(),
                entity.getCreatedAt(), entity.getUpdatedAt()
            );
        });
    }

    public interface SessionCallback {
        void onCreated(String sessionId);
    }
}
```

---

## Phase 8: UseCase 实现 + Hilt DI

### Task 8-1: 实现 UseCase + Hilt 模块

**文件：**
- 创建: `app/src/main/java/com/example/carchat/domain/usecase/SendMessageUseCaseImpl.java`
- 创建: `app/src/main/java/com/example/carchat/domain/usecase/GetSessionsUseCaseImpl.java`
- 创建: `app/src/main/java/com/example/carchat/domain/usecase/DeleteSessionUseCaseImpl.java`
- 创建: `app/src/main/java/com/example/carchat/di/DatabaseModule.java`
- 创建: `app/src/main/java/com/example/carchat/di/RepositoryModule.java`

- [ ] **Step 1: SendMessageUseCaseImpl**

```java
package com.example.carchat.domain.usecase;

import com.example.carchat.data.repository.ChatRepository;
import com.example.carchat.domain.model.Message;

public class SendMessageUseCaseImpl implements SendMessageUseCase {
    private final ChatRepository repository;

    public SendMessageUseCaseImpl(ChatRepository repository) {
        this.repository = repository;
    }

    @Override
    public void execute(String sessionId, String text, boolean webSearch,
                        SendCallback callback) {
        repository.sendMessage(sessionId, text, webSearch, callback);
    }
}
```

- [ ] **Step 2: 其他 UseCase 实现**

```java
// GetSessionsUseCaseImpl
public class GetSessionsUseCaseImpl implements GetSessionsUseCase {
    private final SessionRepository repository;
    // constructor + execute() -> repository.getAllSessions()
}

// DeleteSessionUseCaseImpl
public class DeleteSessionUseCaseImpl implements DeleteSessionUseCase {
    private final SessionRepository repository;
    // constructor + execute() -> repository.deleteSession(id)
}
```

- [ ] **Step 3: Hilt DI 模块**

```java
// DatabaseModule.java
@Module
@InstallIn(SingletonComponent.class)
public class DatabaseModule {
    @Provides @Singleton
    public AppDatabase provideDatabase(Application app) {
        return AppDatabase.getInstance(app);
    }
    @Provides public SessionDao provideSessionDao(AppDatabase db) {
        return db.sessionDao();
    }
    @Provides public MessageDao provideMessageDao(AppDatabase db) {
        return db.messageDao();
    }
}

// RepositoryModule.java
@Module
@InstallIn(SingletonComponent.class)
public class RepositoryModule {
    @Provides @Singleton
    public ChatRepository provideChatRepo(MessageDao dao, ArkApiService api) {
        return new ChatRepository(dao, api);
    }
    @Provides @Singleton
    public SessionRepository provideSessionRepo(SessionDao dao) {
        return new SessionRepository(dao);
    }
    @Provides @Singleton
    public ArkApiService provideArkApi(Application app) {
        return new ArkApiService("");
    }
}
```

---

## Phase 9: ChatViewModel

### Task 9-1: ChatViewModel

**文件：**
- 创建: `app/src/main/java/com/example/carchat/ui/chat/ChatViewModel.java`

- [ ] **Step 1: 创建 ChatViewModel**

```java
package com.example.carchat.ui.chat;

import androidx.lifecycle.*;
import com.example.carchat.domain.model.Message;
import com.example.carchat.domain.usecase.*;
import java.util.*;

public class ChatViewModel extends ViewModel {
    private final SendMessageUseCase sendMessage;
    private final GetSessionsUseCase getSessions;
    private final DeleteSessionUseCase deleteSession;

    private final MutableLiveData<List<Message>> messages = new MutableLiveData<>(new ArrayList<>());
    private final MutableLiveData<Boolean> isLoading = new MutableLiveData<>(false);
    private final MutableLiveData<String> error = new MutableLiveData<>(null);
    private final MutableLiveData<String> sessionId = new MutableLiveData<>(null);

    private boolean webSearchEnabled = true;

    public ChatViewModel(SendMessageUseCase sendMessage,
                         GetSessionsUseCase getSessions,
                         DeleteSessionUseCase deleteSession) {
        this.sendMessage = sendMessage;
        this.getSessions = getSessions;
        this.deleteSession = deleteSession;
    }

    public LiveData<List<Message>> getMessages() { return messages; }
    public LiveData<Boolean> getIsLoading() { return isLoading; }
    public LiveData<String> getError() { return error; }
    public LiveData<String> getSessionId() { return sessionId; }
    public boolean isWebSearchEnabled() { return webSearchEnabled; }

    public void setWebSearchEnabled(boolean enabled) {
        this.webSearchEnabled = enabled;
    }

    public void setSessionId(String id) { sessionId.setValue(id); }

    public void sendText(String text) {
        String sid = sessionId.getValue();
        if (sid == null) return;

        isLoading.setValue(true);
        error.setValue(null);

        sendMessage.execute(sid, text, webSearchEnabled,
            new SendMessageUseCase.SendCallback() {
                @Override
                public void onStreamContent(String delta) {
                    List<Message> current = messages.getValue();
                    if (current != null && !current.isEmpty()) {
                        Message last = current.get(current.size() - 1);
                        if ("assistant".equals(last.getRole()) && last.isStreaming()) {
                            last.setContent(last.getContent() + delta);
                            messages.setValue(new ArrayList<>(current));
                        }
                    }
                }

                @Override
                public void onComplete(Message fullMessage) {
                    List<Message> current = new ArrayList<>(messages.getValue());
                    for (int i = current.size() - 1; i >= 0; i--) {
                        if (current.get(i).getId().equals(fullMessage.getId())) {
                            current.set(i, fullMessage);
                            break;
                        }
                    }
                    messages.setValue(current);
                    isLoading.setValue(false);
                }

                @Override
                public void onError(String err) {
                    error.setValue(err);
                    isLoading.setValue(false);
                }
            });
    }
}
```

---

## Phase 10: ChatFragment XML 布局

### Task 10-1: XML 布局

**文件：**
- 创建: `app/src/main/res/layout/fragment_chat.xml`
- 创建: `app/src/main/res/layout/item_message_text.xml`
- 创建: `app/src/main/res/layout/item_message_image.xml`
- 创建: `app/src/main/res/layout/item_message_file.xml`
- 创建: `app/src/main/res/layout/fragment_session_list.xml`
- 创建: `app/src/main/res/layout/item_session.xml`

- [ ] **Step 1: fragment_chat.xml**

```xml
<?xml version="1.0" encoding="utf-8"?>
<androidx.drawerlayout.widget.DrawerLayout
    xmlns:android="http://schemas.android.com/apk/res/android"
    android:id="@+id/drawerLayout"
    android:layout_width="match_parent"
    android:layout_height="match_parent">

    <LinearLayout
        android:layout_width="match_parent"
        android:layout_height="match_parent"
        android:orientation="vertical">

        <androidx.appcompat.widget.Toolbar
            android:id="@+id/toolbar"
            android:layout_width="match_parent"
            android:layout_height="?attr/actionBarSize"
            android:background="?attr/colorPrimary" />

        <androidx.recyclerview.widget.RecyclerView
            android:id="@+id/messageList"
            android:layout_width="match_parent"
            android:layout_height="0dp"
            android:layout_weight="1"
            android:clipToPadding="false"
            android:padding="8dp" />

        <LinearLayout
            android:id="@+id/inputBar"
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:orientation="horizontal"
            android:padding="8dp"
            android:background="@android:color/white">

            <ImageButton
                android:id="@+id/btnImage"
                android:layout_width="48dp"
                android:layout_height="48dp"
                android:src="@android:drawable/ic_menu_gallery" />

            <ImageButton
                android:id="@+id/btnFile"
                android:layout_width="48dp"
                android:layout_height="48dp"
                android:src="@android:drawable/ic_menu_manage" />

            <EditText
                android:id="@+id/editText"
                android:layout_width="0dp"
                android:layout_height="wrap_content"
                android:layout_weight="1"
                android:hint="输入消息..."
                android:maxLines="4"
                android:imeOptions="actionSend" />

            <ImageButton
                android:id="@+id/btnSend"
                android:layout_width="48dp"
                android:layout_height="48dp"
                android:src="@android:drawable/ic_menu_send" />
        </LinearLayout>
    </LinearLayout>

    <androidx.recyclerview.widget.RecyclerView
        android:id="@+id/sessionDrawer"
        android:layout_width="280dp"
        android:layout_height="match_parent"
        android:layout_gravity="start"
        android:background="@android:color/white" />
</androidx.drawerlayout.widget.DrawerLayout>
```

- [ ] **Step 2: item_message_text.xml**

```xml
<?xml version="1.0" encoding="utf-8"?>
<LinearLayout xmlns:android="http://schemas.android.com/apk/res/android"
    android:layout_width="match_parent"
    android:layout_height="wrap_content"
    android:orientation="vertical"
    android:padding="4dp">

    <TextView
        android:id="@+id/messageContent"
        android:layout_width="wrap_content"
        android:layout_height="wrap_content"
        android:maxWidth="500dp"
        android:padding="12dp"
        android:textSize="16sp" />
</LinearLayout>
```

---

## Phase 11: ChatFragment + MessageAdapter

### Task 11-1: ChatFragment

**文件：**
- 创建: `app/src/main/java/com/example/carchat/ui/chat/ChatFragment.java`
- 创建: `app/src/main/java/com/example/carchat/ui/chat/MessageAdapter.java`

- [ ] **Step 1: 创建 MessageAdapter（多种 ViewType）**

```java
package com.example.carchat.ui.chat;

import android.view.*;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.example.carchat.R;
import com.example.carchat.domain.model.Message;
import java.util.List;

public class MessageAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {
    private static final int TYPE_TEXT_USER = 0;
    private static final int TYPE_TEXT_ASSISTANT = 1;
    private static final int TYPE_IMAGE = 2;
    private static final int TYPE_FILE = 3;

    private List<Message> messages;

    public MessageAdapter(List<Message> messages) {
        this.messages = messages;
    }

    @Override
    public int getItemViewType(int position) {
        Message msg = messages.get(position);
        if ("image".equals(msg.getContentType())) return TYPE_IMAGE;
        if ("pdf".equals(msg.getContentType()) || "txt".equals(msg.getContentType()))
            return TYPE_FILE;
        return "user".equals(msg.getRole()) ? TYPE_TEXT_USER : TYPE_TEXT_ASSISTANT;
    }

    @NonNull @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inflater = LayoutInflater.from(parent.getContext());
        View view;
        switch (viewType) {
            case TYPE_TEXT_USER:
                view = inflater.inflate(R.layout.item_message_text, parent, false);
                return new TextViewHolder(view, true);
            case TYPE_TEXT_ASSISTANT:
                view = inflater.inflate(R.layout.item_message_text, parent, false);
                return new TextViewHolder(view, false);
            case TYPE_IMAGE:
                view = inflater.inflate(R.layout.item_message_image, parent, false);
                return new ImageViewHolder(view);
            default:
                view = inflater.inflate(R.layout.item_message_file, parent, false);
                return new FileViewHolder(view);
        }
    }

    @Override public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        // 绑定数据——Phase 12 (Markdown) + Phase 13 (Glide) 中填充
    }

    @Override public int getItemCount() { return messages.size(); }

    public void updateMessages(List<Message> newMessages) {
        this.messages = newMessages;
        notifyDataSetChanged();
    }

    static class TextViewHolder extends RecyclerView.ViewHolder {
        TextView content;
        TextViewHolder(View itemView, boolean isUser) { super(itemView); content = itemView.findViewById(R.id.messageContent); }
    }
    static class ImageViewHolder extends RecyclerView.ViewHolder {
        ImageViewHolder(View itemView) { super(itemView); }
    }
    static class FileViewHolder extends RecyclerView.ViewHolder {
        FileViewHolder(View itemView) { super(itemView); }
    }
}
```

---

## Phase 12-14: Markdown、图片、文件

### Task 12-1: Markdown 渲染 + Glide 集成

**文件：**
- 创建: `app/src/main/java/com/example/carchat/ui/common/MarkdownRenderer.java`
- 修改: `MessageAdapter.java` 绑定中使用 Markwon

- [ ] **Step 1: MarkdownRenderer**

```java
package com.example.carchat.ui.common;

import android.text.SpannableStringBuilder;
import android.widget.TextView;
import io.noties.markwon.Markwon;

public class MarkdownRenderer {
    private final Markwon markwon;

    public MarkdownRenderer(Markwon markwon) {
        this.markwon = markwon;
    }

    public void render(TextView textView, String markdown) {
        if (markdown == null) return;
        markwon.setMarkdown(textView, markdown);
    }
}
```

### Task 13-1: Glide 加载图片

**文件：**
- 修改: `MessageAdapter.java`（onBindViewHolder 补充）

- [ ] **Step 1: 在 ImageViewHolder 绑定图片**

在 `MessageAdapter.onBindViewHolder` 中添加：

```java
if (holder instanceof ImageViewHolder) {
    Message msg = messages.get(position);
    com.bumptech.glide.Glide.with(holder.itemView)
        .load(msg.getContent())
        .into(((ImageViewHolder) holder).imageView);
}
```

`ImageViewHolder` 中需增加 `ImageView imageView` 字段：

```java
static class ImageViewHolder extends RecyclerView.ViewHolder {
    ImageView imageView;
    ImageViewHolder(View itemView) {
        super(itemView);
        imageView = itemView.findViewById(R.id.messageImage);
    }
}
```

添加 `item_message_image.xml` 中的 `ImageView`：

```xml
<!-- 在 item_message_image.xml 中添加 -->
<ImageView
    android:id="@+id/messageImage"
    android:layout_width="200dp"
    android:layout_height="200dp"
    android:scaleType="centerCrop" />
```

### Task 14-1: 文件选择 + 内容读取

**文件：**
- 创建: `app/src/main/java/com/example/carchat/ui/common/FilePickerHelper.java`

- [ ] **Step 1: ActivityResultContract 选择器**

```java
package com.example.carchat.ui.common;

import android.content.Context;
import android.net.Uri;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;

public class FilePickerHelper {
    public static String readTextContent(Context context, Uri uri) {
        try (InputStream is = context.getContentResolver().openInputStream(uri);
             BufferedReader reader = new BufferedReader(new InputStreamReader(is))) {
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line).append("\n");
            }
            return sb.toString();
        } catch (Exception e) {
            return null;
        }
    }
}
```

---

## Phase 15: SessionListFragment

### Task 15-1: 会话列表

**文件：**
- 创建: `app/src/main/java/com/example/carchat/ui/sessionlist/SessionListFragment.java`
- 创建: `app/src/main/java/com/example/carchat/ui/sessionlist/SessionListViewModel.java`
- 创建: `app/src/main/java/com/example/carchat/ui/sessionlist/SessionAdapter.java`

- [ ] **Step 1: SessionListViewModel**

```java
package com.example.carchat.ui.sessionlist;

import androidx.lifecycle.*;
import com.example.carchat.domain.model.Session;
import com.example.carchat.domain.usecase.*;
import java.util.List;

public class SessionListViewModel extends ViewModel {
    private final GetSessionsUseCase getSessions;
    private final DeleteSessionUseCase deleteSession;

    public SessionListViewModel(GetSessionsUseCase getSessions,
                                DeleteSessionUseCase deleteSession) {
        this.getSessions = getSessions;
        this.deleteSession = deleteSession;
    }

    public LiveData<List<Session>> getSessions() {
        return getSessions.execute();
    }

    public void deleteSession(String id) {
        deleteSession.execute(id);
    }
}
```

- [ ] **Step 2: SessionAdapter + Fragment**

```java
// SessionAdapter.java
public class SessionAdapter extends RecyclerView.Adapter<SessionAdapter.ViewHolder> {
    private List<Session> sessions;
    private OnSessionClickListener listener;

    public interface OnSessionClickListener {
        void onSessionClick(String sessionId);
        void onSessionDelete(String sessionId);
    }

    @NonNull @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
            .inflate(R.layout.item_session, parent, false);
        return new ViewHolder(view);
    }

    @Override public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Session session = sessions.get(position);
        holder.title.setText(session.getTitle());
        holder.time.setText(new java.text.SimpleDateFormat("MM/dd HH:mm",
            java.util.Locale.getDefault()).format(new java.util.Date(session.getUpdatedAt())));
        holder.itemView.setOnClickListener(v ->
            listener.onSessionClick(session.getId()));
        holder.deleteBtn.setOnClickListener(v ->
            listener.onSessionDelete(session.getId()));
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView title, time;
        ImageButton deleteBtn;
        ViewHolder(View v) {
            super(v);
            title = v.findViewById(R.id.sessionTitle);
            time = v.findViewById(R.id.sessionTime);
            deleteBtn = v.findViewById(R.id.btnDeleteSession);
        }
    }
}
```

```xml
<!-- item_session.xml -->
<LinearLayout xmlns:android="http://schemas.android.com/apk/res/android"
    android:layout_width="match_parent"
    android:layout_height="64dp"
    android:gravity="center_vertical"
    android:padding="12dp"
    android:orientation="horizontal">

    <LinearLayout
        android:layout_width="0dp"
        android:layout_height="wrap_content"
        android:layout_weight="1"
        android:orientation="vertical">
        <TextView android:id="@+id/sessionTitle"
            android:layout_width="wrap_content"
            android:layout_height="wrap_content"
            android:textSize="16sp"
            android:maxLines="1" />
        <TextView android:id="@+id/sessionTime"
            android:layout_width="wrap_content"
            android:layout_height="wrap_content"
            android:textSize="12sp"
            android:textColor="@color/text_secondary" />
    </LinearLayout>

    <ImageButton
        android:id="@+id/btnDeleteSession"
        android:layout_width="40dp"
        android:layout_height="40dp"
        android:src="@android:drawable/ic_menu_delete"
        android:background="?attr/selectableItemBackgroundBorderless" />
</LinearLayout>
```

```java
// SessionListFragment.java 关键绑定
View view = inflater.inflate(R.layout.fragment_session_list, container, false);
RecyclerView recyclerView = view.findViewById(R.id.sessionRecycler);
recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
sessionAdapter = new SessionAdapter();
recyclerView.setAdapter(sessionAdapter);

viewModel.getSessions().observe(getViewLifecycleOwner(), sessions -> {
    sessionAdapter.updateSessions(sessions);
});
```

---

## Phase 16: 导航与 Drawer

### Task 16-1: Navigation + Drawer 切换

**文件：**
- 创建: `app/src/main/res/navigation/nav_graph.xml`
- 创建: `app/src/main/java/com/example/carchat/ui/MainActivity.java`

- [ ] **Step 1: nav_graph.xml**

```xml
<?xml version="1.0" encoding="utf-8"?>
<navigation xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:app="http://schemas.android.com/apk/res-auto"
    android:id="@+id/nav_graph"
    app:startDestination="@id/chatFragment">

    <fragment
        android:id="@+id/chatFragment"
        android:name="com.example.carchat.ui.chat.ChatFragment" />
</navigation>
```

- [ ] **Step 2: MainActivity**

```java
package com.example.carchat.ui;

import android.os.Bundle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;
import androidx.recyclerview.widget.RecyclerView;
import com.example.carchat.R;
import com.example.carchat.databinding.ActivityMainBinding;
import com.example.carchat.ui.sessionlist.SessionAdapter;
import dagger.hilt.android.AndroidEntryPoint;

@AndroidEntryPoint
public class MainActivity extends AppCompatActivity {
    private ActivityMainBinding binding;
    private NavController navController;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        NavHostFragment navHost = (NavHostFragment) getSupportFragmentManager()
            .findFragmentById(R.id.navHostFragment);
        navController = navHost.getNavController();

        // 会话列表点击 -> 通过 Fragment 通信切换会话
        // 具体由 ChatFragment 中的 Listener 处理
    }
}
```

---

## Phase 17: 联网搜索开关

### Task 17-1: ActionBar Toggle

**文件：**
- 修改: `ChatFragment.java`
- 创建: `app/src/main/res/menu/menu_chat.xml`

- [ ] **Step 1: menu_chat.xml**

```xml
<?xml version="1.0" encoding="utf-8"?>
<menu xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:app="http://schemas.android.com/apk/res-auto">
    <item
        android:id="@+id/action_web_search"
        android:title="联网搜索"
        app:showAsAction="always" />
    <item
        android:id="@+id/action_settings"
        android:title="设置"
        app:showAsAction="never" />
</menu>
```

- [ ] **Step 2: 在 ChatFragment 中绑定 toggle**

```java
Toolbar toolbar = view.findViewById(R.id.toolbar);
toolbar.inflateMenu(R.menu.menu_chat);
MenuItem searchItem = toolbar.getMenu().findItem(R.id.action_web_search);
searchItem.setActionView(new SwitchCompat(toolbar.getContext()));
SwitchCompat toggle = (SwitchCompat) searchItem.getActionView();
toggle.setChecked(viewModel.isWebSearchEnabled());
toggle.setOnCheckedChangeListener((btn, isChecked) ->
    viewModel.setWebSearchEnabled(isChecked)
);
toolbar.setNavigationIcon(androidx.appcompat.R.drawable.abc_ic_menu_overflow_material);
toolbar.setNavigationOnClickListener(v -> {
    DrawerLayout drawer = view.findViewById(R.id.drawerLayout);
    drawer.openDrawer(GravityCompat.START);
});
```

---

## Phase 18: 错误处理 + 重试

### Task 18-1: 错误 UI 反馈

**文件：**
- 修改: `ChatFragment.java`
- 修改: `item_message_text.xml`（添加重试按钮）

- [ ] **Step 1: 网络错误横幅 + 重试按钮**

```java
// 在 ChatFragment 中观察 viewModel.getError()
viewModel.getError().observe(getViewLifecycleOwner(), error -> {
    if (error != null) {
        Snackbar.make(binding.getRoot(), error, Snackbar.LENGTH_LONG)
            .setAction("重试", v -> retryLastMessage())
            .show();
    }
});
```

---

## Phase 19: API Key 管理

### Task 19-1: EncryptedSharedPreferences

**文件：**
- 创建: `app/src/main/java/com/example/carchat/data/local/ApiKeyManager.java`

- [ ] **Step 1: ApiKeyManager**

```java
package com.example.carchat.data.local;

import android.content.Context;
import androidx.security.crypto.EncryptedSharedPreferences;
import androidx.security.crypto.MasterKey;

public class ApiKeyManager {
    private static final String PREF_NAME = "secure_prefs";
    private static final String KEY_API_KEY = "api_key";

    public static void saveApiKey(Context context, String apiKey) {
        try {
            MasterKey masterKey = new MasterKey.Builder(context)
                .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                .build();
            EncryptedSharedPreferences prefs = (EncryptedSharedPreferences)
                EncryptedSharedPreferences.create(context, PREF_NAME,
                    masterKey, EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                    EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM);
            prefs.edit().putString(KEY_API_KEY, apiKey).apply();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static String getApiKey(Context context) {
        try {
            MasterKey masterKey = new MasterKey.Builder(context)
                .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                .build();
            EncryptedSharedPreferences prefs = (EncryptedSharedPreferences)
                EncryptedSharedPreferences.create(context, PREF_NAME,
                    masterKey, EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                    EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM);
            return prefs.getString(KEY_API_KEY, "");
        } catch (Exception e) {
            return "";
        }
    }
}
```

---

## Phase 20: ViewModel 单元测试

### Task 20-1: Mockito 测试

**文件：**
- 创建: `app/src/test/java/com/example/carchat/ui/chat/ChatViewModelTest.java`

- [ ] **Step 1: ChatViewModelTest**

```java
package com.example.carchat.ui.chat;

import org.junit.*;
import org.mockito.*;
import static org.mockito.Mockito.*;

public class ChatViewModelTest {
    @Mock SendMessageUseCase sendMessage;
    @Mock GetSessionsUseCase getSessions;
    @Mock DeleteSessionUseCase deleteSession;

    private ChatViewModel viewModel;

    @Before
    public void setup() {
        MockitoAnnotations.openMocks(this);
        viewModel = new ChatViewModel(sendMessage, getSessions, deleteSession);
    }

    @Test
    public void sendMessage_updatesLoadingState() {
        viewModel.setSessionId("test-session");
        viewModel.sendText("hello");
        Assert.assertTrue(viewModel.getIsLoading().getValue());
    }
}
```

---

## 自检清单

- [ ] Phase 2 的 Entity 字段是否与 Phase 4 的 Domain 模型一致
- [ ] Phase 5 (ArkApiService) 的回调是否与 Phase 6 (ChatRepository) 匹配
- [ ] Phase 11 的 MessageAdapter ViewType 是否覆盖 Phase 12-14 的消息类型
- [ ] 所有 Phase 的 Phase 0 的 Gson 依赖是否已添加
- [ ] Hilt 的 @AndroidEntryPoint 是否标注在 MainActivity 上
