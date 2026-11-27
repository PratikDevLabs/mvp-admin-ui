package com.mvp.admin;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import java.util.List;

/** Keys list ka adapter — har row mein key + badges + action buttons. */
public class KeyAdapter extends BaseAdapter {

    public interface Listener {
        void onCopy(String key);
        void onExtend(String key, int days);
        void onToggle(String key, String currentStatus);
        void onDelete(String key);
    }

    private final android.content.Context ctx;
    private final List<KeyItem> items;
    private final Listener listener;

    public KeyAdapter(android.content.Context ctx, List<KeyItem> items, Listener listener) {
        this.ctx = ctx;
        this.items = items;
        this.listener = listener;
    }

    @Override public int getCount() { return items.size(); }
    @Override public Object getItem(int i) { return items.get(i); }
    @Override public long getItemId(int i) { return i; }

    @Override
    public View getView(int pos, View convertView, ViewGroup parent) {
        View v = convertView;
        if (v == null) {
            v = LayoutInflater.from(ctx).inflate(R.layout.row_key, parent, false);
        }
        KeyItem item = items.get(pos);

        TextView tvKey = v.findViewById(R.id.rowKey);
        TextView tvStatus = v.findViewById(R.id.rowStatus);
        TextView tvVip = v.findViewById(R.id.rowVip);
        TextView tvAdmin = v.findViewById(R.id.rowAdmin);
        TextView tvExpiry = v.findViewById(R.id.rowExpiry);
        TextView tvDays = v.findViewById(R.id.rowDays);
        Button btn7 = v.findViewById(R.id.btnPlus7);
        Button btn30 = v.findViewById(R.id.btnPlus30);
        Button btnToggle = v.findViewById(R.id.btnToggle);
        Button btnDelete = v.findViewById(R.id.btnDelete);

        tvKey.setText(item.key);
        tvKey.setOnClickListener(vv -> listener.onCopy(item.key));

        boolean active = "active".equalsIgnoreCase(item.status);
        tvStatus.setText(active ? "ACTIVE" : (item.status.isEmpty() ? "?" : item.status.toUpperCase()));
        tvStatus.setBackgroundResource(active ? R.drawable.bg_badge_green : R.drawable.bg_badge_red);
        tvStatus.setTextColor(ContextCompat.getColor(ctx, active ? R.color.green : R.color.red));

        tvVip.setVisibility(item.vip ? View.VISIBLE : View.GONE);
        tvAdmin.setVisibility("admin".equalsIgnoreCase(item.createBy) ? View.VISIBLE : View.GONE);

        tvExpiry.setText("Valid till: " + item.expiryDate);
        tvDays.setText(item.expired ? "EXPIRED" : item.daysLeft + " din left");
        tvDays.setTextColor(ContextCompat.getColor(ctx, item.expired ? R.color.red : R.color.dim));

        v.setAlpha(item.expired ? 0.55f : 1f);

        btn7.setOnClickListener(vv -> listener.onExtend(item.key, 7));
        btn30.setOnClickListener(vv -> listener.onExtend(item.key, 30));
        btnToggle.setText(active ? "⏸" : "▶");
        btnToggle.setOnClickListener(vv -> listener.onToggle(item.key, item.status));
        btnDelete.setOnClickListener(vv -> listener.onDelete(item.key));

        return v;
    }
}
