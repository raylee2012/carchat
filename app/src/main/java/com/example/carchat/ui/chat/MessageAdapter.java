package com.example.carchat.ui.chat;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.carchat.R;
import com.example.carchat.domain.model.Message;
import com.example.carchat.ui.common.MarkdownRenderer;
import com.example.carchat.ui.common.VideoSearchHelper;

import java.util.List;

public class MessageAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    private static final int TYPE_USER_TEXT = 0;
    private static final int TYPE_ASSISTANT_TEXT = 1;
    private static final int TYPE_USER_IMAGE = 2;
    private static final int TYPE_ASSISTANT_IMAGE = 3;
    private static final int TYPE_FILE = 4;
    private static final int TYPE_TYPING = 5;
    private static final int TYPE_LOADING_MORE = 6;
    private static final int TYPE_TOOL_PLAN = 7;
    private static final int TYPE_VIDEO_SEARCH = 8;

    private OnImageClickListener imageClickListener;

    public interface OnImageClickListener {
        void onImageClick(String messageId, String sessionId);
    }

    public void setOnImageClickListener(OnImageClickListener listener) {
        this.imageClickListener = listener;
    }

    private List<Message> messages;
    private final MarkdownRenderer markdownRenderer;
    private boolean isLoadingMore = false;

    public MessageAdapter(List<Message> messages, MarkdownRenderer markdownRenderer) {
        this.messages = messages;
        this.markdownRenderer = markdownRenderer;
    }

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
        if ("tool_plan".equals(contentType)) return TYPE_TOOL_PLAN;
        if ("video_search".equals(contentType)) return TYPE_VIDEO_SEARCH;
        return "user".equals(msg.getRole()) ? TYPE_USER_TEXT : TYPE_ASSISTANT_TEXT;
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inflater = LayoutInflater.from(parent.getContext());
        switch (viewType) {
            case TYPE_USER_TEXT: {
                View view = inflater.inflate(R.layout.item_message_user_text, parent, false);
                return new TextViewHolder(view);
            }
            case TYPE_ASSISTANT_TEXT: {
                View view = inflater.inflate(R.layout.item_message_assistant_text, parent, false);
                return new TextViewHolder(view);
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
            case TYPE_TOOL_PLAN: {
                View view = inflater.inflate(R.layout.item_tool_plan, parent, false);
                return new ToolPlanViewHolder(view);
            }
            case TYPE_VIDEO_SEARCH: {
                View view = inflater.inflate(R.layout.item_message_video_search, parent, false);
                return new VideoSearchViewHolder(view);
            }
            default: {
                View view = inflater.inflate(R.layout.item_message_file, parent, false);
                return new FileViewHolder(view);
            }
        }
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        int viewType = holder.getItemViewType();
        if (viewType == TYPE_LOADING_MORE) return;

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
                String messageId = msg.getId();
                String sessionId = msg.getSessionId();
                holder.itemView.setOnClickListener(v -> {
                    if (imageClickListener != null) {
                        imageClickListener.onImageClick(messageId, sessionId);
                    }
                });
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
                case TYPE_TOOL_PLAN:
                    ToolPlanViewHolder planHolder = (ToolPlanViewHolder) holder;
                    if (msg.getToolCalls() != null && msg.getDecisionConsumer() != null) {
                        planHolder.bind(msg.getToolCalls(), msg.getDecisionConsumer());
                    } else {
                        planHolder.bindCompleted(msg.getToolCalls());
                    }
                    break;
                case TYPE_VIDEO_SEARCH:
                    ((VideoSearchViewHolder) holder).bind(msg.getContent());
                    break;
        }
    }

    @Override
    public void onViewRecycled(@NonNull RecyclerView.ViewHolder holder) {
        super.onViewRecycled(holder);
        if (holder instanceof TypingViewHolder) {
            ((TypingViewHolder) holder).cancelAnimation();
        }
    }

    public void updateMessages(List<Message> newMessages) {
        this.messages = newMessages;
        notifyDataSetChanged();
    }

    public void addMessage(Message msg) {
        this.messages.add(msg);
        notifyItemInserted(messages.size() - 1);
    }

    public void updateLastItem(Message msg) {
        if (messages.isEmpty()) return;
        int pos = messages.size() - 1;
        messages.set(pos, msg);
        notifyItemChanged(pos);
    }

    public void setMessageList(List<Message> list) {
        this.messages = list;
    }

    public long getOldestMessageTime() {
        if (messages.isEmpty()) return Long.MAX_VALUE;
        return messages.get(0).getCreatedAt();
    }

    static class TextViewHolder extends RecyclerView.ViewHolder {
        TextView content;

        TextViewHolder(View itemView) {
            super(itemView);
            content = itemView.findViewById(R.id.messageContent);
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
            if (lottieView != null) {
                lottieView.playAnimation();
            }
        }

        void cancelAnimation() {
            if (lottieView != null) {
                lottieView.cancelAnimation();
            }
        }
    }

    static class LoadingMoreViewHolder extends RecyclerView.ViewHolder {
        LoadingMoreViewHolder(View itemView) {
            super(itemView);
        }
    }

    static class VideoSearchViewHolder extends RecyclerView.ViewHolder {
        private final TextView tvTitle;
        private final com.google.android.material.button.MaterialButton btnOpen;

        VideoSearchViewHolder(View itemView) {
            super(itemView);
            tvTitle = itemView.findViewById(R.id.tvVideoTitle);
            btnOpen = itemView.findViewById(R.id.btnOpenDouyin);
        }

        void bind(String keyword) {
            tvTitle.setText("🎬 搜索：" + keyword);
            btnOpen.setOnClickListener(v ->
                VideoSearchHelper.openDouyinSearch(v.getContext(), keyword));
        }
    }
}
