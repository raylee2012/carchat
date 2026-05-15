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

import java.util.List;

public class MessageAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    private static final int TYPE_TEXT_USER = 0;
    private static final int TYPE_TEXT_ASSISTANT = 1;
    private static final int TYPE_IMAGE = 2;
    private static final int TYPE_FILE = 3;
    private static final int TYPE_TYPING = 4;

    private List<Message> messages;
    private final MarkdownRenderer markdownRenderer;

    public MessageAdapter(List<Message> messages, MarkdownRenderer markdownRenderer) {
        this.messages = messages;
        this.markdownRenderer = markdownRenderer;
    }

    @Override
    public int getItemViewType(int position) {
        Message msg = messages.get(position);
        String contentType = msg.getContentType();
        if ("typing".equals(contentType)) return TYPE_TYPING;
        if ("image".equals(contentType)) return TYPE_IMAGE;
        if ("pdf".equals(contentType) || "txt".equals(contentType)) return TYPE_FILE;
        return "user".equals(msg.getRole()) ? TYPE_TEXT_USER : TYPE_TEXT_ASSISTANT;
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inflater = LayoutInflater.from(parent.getContext());
        switch (viewType) {
            case TYPE_TEXT_USER: {
                View view = inflater.inflate(R.layout.item_message_text, parent, false);
                return new TextViewHolder(view, true);
            }
            case TYPE_TEXT_ASSISTANT: {
                View view = inflater.inflate(R.layout.item_message_text, parent, false);
                return new TextViewHolder(view, false);
            }
            case TYPE_IMAGE: {
                View view = inflater.inflate(R.layout.item_message_image, parent, false);
                return new ImageViewHolder(view);
            }
            case TYPE_TYPING: {
                View view = inflater.inflate(R.layout.item_typing_indicator, parent, false);
                return new TypingViewHolder(view);
            }
            default: {
                View view = inflater.inflate(R.layout.item_message_file, parent, false);
                return new FileViewHolder(view);
            }
        }
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        Message msg = messages.get(position);
        switch (holder.getItemViewType()) {
            case TYPE_TEXT_USER:
            case TYPE_TEXT_ASSISTANT: {
                TextViewHolder textHolder = (TextViewHolder) holder;
                String content = msg.getContent() != null ? msg.getContent() : "";
                markdownRenderer.render(textHolder.content, content);

                if ("user".equals(msg.getRole())) {
                    textHolder.content.setBackgroundResource(android.R.color.holo_blue_light);
                } else {
                    textHolder.content.setBackgroundResource(android.R.color.white);
                }
                break;
            }
            case TYPE_IMAGE: {
                ImageViewHolder imageHolder = (ImageViewHolder) holder;
                android.widget.FrameLayout.LayoutParams params =
                    (android.widget.FrameLayout.LayoutParams) imageHolder.imageView.getLayoutParams();
                params.gravity = "user".equals(msg.getRole())
                    ? android.view.Gravity.END : android.view.Gravity.START;
                imageHolder.imageView.setLayoutParams(params);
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

    @Override
    public void onViewRecycled(@NonNull RecyclerView.ViewHolder holder) {
        super.onViewRecycled(holder);
        if (holder instanceof TypingViewHolder) {
            ((TypingViewHolder) holder).cancelAnimation();
        }
    }

    @Override
    public int getItemCount() {
        return messages.size();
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

    static class TextViewHolder extends RecyclerView.ViewHolder {
        TextView content;

        TextViewHolder(View itemView, boolean isUser) {
            super(itemView);
            content = itemView.findViewById(R.id.messageContent);
            android.widget.FrameLayout.LayoutParams params =
                (android.widget.FrameLayout.LayoutParams) content.getLayoutParams();
            params.gravity = isUser ? android.view.Gravity.END : android.view.Gravity.START;
            content.setLayoutParams(params);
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
}
