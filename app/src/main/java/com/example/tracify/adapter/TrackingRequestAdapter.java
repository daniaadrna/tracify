package com.example.tracify.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.example.tracify.R;
import com.example.tracify.model.TrackingRequest;
import java.util.List;

public class TrackingRequestAdapter extends RecyclerView.Adapter<TrackingRequestAdapter.ViewHolder> {

    private List<TrackingRequest> requestList;
    private OnRequestActionListener listener;

    public interface OnRequestActionListener {
        void onAccept(TrackingRequest request);
        void onReject(TrackingRequest request);
    }

    public TrackingRequestAdapter(List<TrackingRequest> requestList, OnRequestActionListener listener) {
        this.requestList = requestList;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_tracking_request, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        TrackingRequest request = requestList.get(position);
        holder.emailTextView.setText(request.getRequesterEmail());

        holder.acceptButton.setOnClickListener(v -> listener.onAccept(request));
        holder.rejectButton.setOnClickListener(v -> listener.onReject(request));
    }

    @Override
    public int getItemCount() {
        return requestList.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        public TextView emailTextView;
        public Button acceptButton;
        public Button rejectButton;

        public ViewHolder(View view) {
            super(view);
            emailTextView = view.findViewById(R.id.emailTextView);
            acceptButton = view.findViewById(R.id.acceptButton);
            rejectButton = view.findViewById(R.id.rejectButton);
        }
    }
}