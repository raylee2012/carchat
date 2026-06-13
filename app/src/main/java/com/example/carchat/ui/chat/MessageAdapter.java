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
import com.example.carchat.ui.common.NavigationHelper;
import com.example.carchat.ui.common.VideoSearchHelper;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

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
    private static final int TYPE_NAVI_CONFIRM = 9;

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
    private final Set<String> canceledNaviConfirmIds = new HashSet<>();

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
        if ("navi_confirm".equals(contentType)) return TYPE_NAVI_CONFIRM;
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
            case TYPE_NAVI_CONFIRM: {
                View view = inflater.inflate(R.layout.item_message_navi_confirm, parent, false);
                return new NaviConfirmViewHolder(view);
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
                textHolder.bindReasoning(msg, viewType == TYPE_ASSISTANT_TEXT, this);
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
                case TYPE_NAVI_CONFIRM:
                    ((NaviConfirmViewHolder) holder).bind(
                        msg.getId(),
                        msg.getContent(),
                        isNaviConfirmCanceled(msg.getId()),
                        this::markNaviConfirmCanceled);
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

    boolean isNaviConfirmCanceled(String messageId) {
        return messageId != null && canceledNaviConfirmIds.contains(messageId);
    }

    void markNaviConfirmCanceled(String messageId) {
        if (messageId != null) {
            canceledNaviConfirmIds.add(messageId);
        }
    }

    static class TextViewHolder extends RecyclerView.ViewHolder {
        TextView content;
        View reasoningHeader;
        TextView reasoningToggle;
        TextView reasoningTitle;
        TextView reasoningContent;
        View reasoningDivider;

        TextViewHolder(View itemView) {
            super(itemView);
            content = itemView.findViewById(R.id.messageContent);
            reasoningHeader = itemView.findViewById(R.id.reasoningHeader);
            reasoningToggle = itemView.findViewById(R.id.reasoningToggle);
            reasoningTitle = itemView.findViewById(R.id.reasoningTitle);
            reasoningContent = itemView.findViewById(R.id.reasoningContent);
            reasoningDivider = itemView.findViewById(R.id.reasoningDivider);
        }

        void bindReasoning(Message msg, boolean assistantText, RecyclerView.Adapter<?> adapter) {
            boolean showReasoning = assistantText && msg.hasReasoning() && reasoningHeader != null;
            if (!showReasoning) {
                if (reasoningHeader != null) reasoningHeader.setVisibility(View.GONE);
                if (reasoningContent != null) reasoningContent.setVisibility(View.GONE);
                if (reasoningDivider != null) reasoningDivider.setVisibility(View.GONE);
                if (reasoningHeader != null) reasoningHeader.setOnClickListener(null);
                return;
            }

            reasoningHeader.setVisibility(View.VISIBLE);
            reasoningToggle.setText(msg.isReasoningExpanded() ? "▼" : "▶");
            reasoningTitle.setText(msg.getReasoningTitle());
            reasoningContent.setText(msg.getReasoningDisplayText());
            reasoningContent.setVisibility(msg.isReasoningExpanded() ? View.VISIBLE : View.GONE);
            reasoningDivider.setVisibility(View.VISIBLE);
            reasoningHeader.setOnClickListener(v -> {
                int position = getBindingAdapterPosition();
                if (position == RecyclerView.NO_POSITION) return;
                msg.setReasoningExpanded(!msg.isReasoningExpanded());
                adapter.notifyItemChanged(position);
            });
        }

        int getBindingAdapterPosition() {
            return getAdapterPosition();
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
        private final TextView tvSubtitle;
        private final com.google.android.material.button.MaterialButton btnOpen;

        VideoSearchViewHolder(View itemView) {
            super(itemView);
            tvTitle = itemView.findViewById(R.id.tvVideoTitle);
            tvSubtitle = itemView.findViewById(R.id.tvVideoSubtitle);
            btnOpen = itemView.findViewById(R.id.btnOpenVideo);
        }

        void bind(String keyword) {
            tvTitle.setText("🎬 搜索：" + keyword);
            String platform = com.example.carchat.data.local.ApiKeyManager
                .getVideoSearchPlatform(itemView.getContext());
            switch (platform) {
                case com.example.carchat.data.local.ApiKeyManager.PLATFORM_BILIBILI:
                    tvSubtitle.setText("点击跳转B站查看搜索结果");
                    btnOpen.setText("打开B站 →");
                    break;
                case com.example.carchat.data.local.ApiKeyManager.PLATFORM_IQIYI:
                    tvSubtitle.setText("点击跳转爱奇艺查看搜索结果");
                    btnOpen.setText("打开爱奇艺 →");
                    break;
                default:
                    tvSubtitle.setText("点击跳转抖音查看搜索结果");
                    btnOpen.setText("打开抖音 →");
                    break;
            }
            btnOpen.setOnClickListener(v ->
                VideoSearchHelper.openVideoSearch(v.getContext(), keyword));
        }
    }

    static class NaviConfirmViewHolder extends RecyclerView.ViewHolder {
        private final TextView tvTitle;
        private final TextView tvSubtitle;
        private final TextView tvBatteryWarning;
        private final com.google.android.material.button.MaterialButton btnCancel;
        private final com.google.android.material.button.MaterialButton btnStart;

        NaviConfirmViewHolder(View itemView) {
            super(itemView);
            tvTitle = itemView.findViewById(R.id.tvNaviTitle);
            tvSubtitle = itemView.findViewById(R.id.tvNaviSubtitle);
            tvBatteryWarning = itemView.findViewById(R.id.tvBatteryWarning);
            btnCancel = itemView.findViewById(R.id.btnCancel);
            btnStart = itemView.findViewById(R.id.btnStartNavi);
        }

        void bind(String messageId, String content, boolean canceled, java.util.function.Consumer<String> onCancel) {
            NaviConfirmData data = parseNaviContent(content);
            if (data == null) {
                tvTitle.setText("导航信息异常");
                tvSubtitle.setText("请重新发起导航");
                tvBatteryWarning.setVisibility(View.GONE);
                btnCancel.setVisibility(View.GONE);
                btnStart.setText("无法开始");
                btnStart.setEnabled(false);
                btnStart.setOnClickListener(null);
                btnCancel.setOnClickListener(null);
                return;
            }

            btnStart.setEnabled(true);
            btnStart.setText("开始导航 →");
            tvTitle.setText("🧭 导航到" + data.dest);
            tvSubtitle.setText("距离 " + data.dist + " · 预计 " + data.eta);

            if (canceled) {
                tvBatteryWarning.setVisibility(View.GONE);
                btnCancel.setVisibility(View.GONE);
                btnStart.setText("已取消");
                btnStart.setEnabled(false);
                btnStart.setOnClickListener(null);
                btnCancel.setOnClickListener(null);
            } else if (data.battery < 10) {
                tvBatteryWarning.setText("⚠️ 当前电量仅" + data.battery + "%，续航" + data.range
                    + "km，建议先充电再出发");
                tvBatteryWarning.setVisibility(View.VISIBLE);
                btnCancel.setVisibility(View.VISIBLE);
                btnStart.setOnClickListener(v ->
                    NavigationHelper.startNavigation(v.getContext(), data.dest, data.lat, data.lon));
                btnCancel.setOnClickListener(v -> {
                    if (onCancel != null) {
                        onCancel.accept(messageId);
                    }
                    tvBatteryWarning.setVisibility(View.GONE);
                    btnCancel.setVisibility(View.GONE);
                    btnStart.setText("已取消");
                    btnStart.setEnabled(false);
                    btnStart.setOnClickListener(null);
                    btnCancel.setOnClickListener(null);
                });
            } else {
                tvBatteryWarning.setVisibility(View.GONE);
                btnCancel.setVisibility(View.GONE);
                btnStart.setOnClickListener(v ->
                    NavigationHelper.startNavigation(v.getContext(), data.dest, data.lat, data.lon));
                btnCancel.setOnClickListener(null);
            }
        }
    }

    static NaviConfirmData parseNaviContent(String content) {
        if (content == null) return null;
        String[] parts = content.split("\\|", -1);
        if (parts.length < 7) return null;
        try {
            return new NaviConfirmData(
                parts[0],
                parts[1],
                parts[2],
                Double.parseDouble(parts[3]),
                Double.parseDouble(parts[4]),
                Integer.parseInt(parts[5]),
                Integer.parseInt(parts[6])
            );
        } catch (NumberFormatException e) {
            return null;
        }
    }

    static class NaviConfirmData {
        final String dest;
        final String dist;
        final String eta;
        final double lat;
        final double lon;
        final int battery;
        final int range;

        NaviConfirmData(String dest, String dist, String eta, double lat, double lon, int battery, int range) {
            this.dest = dest;
            this.dist = dist;
            this.eta = eta;
            this.lat = lat;
            this.lon = lon;
            this.battery = battery;
            this.range = range;
        }
    }
}
