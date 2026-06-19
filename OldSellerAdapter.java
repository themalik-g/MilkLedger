package com.milkledger;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.TextView;
import java.util.List;

public class OldSellerAdapter extends BaseAdapter {
    private Context context;
    private List<OldSeller> sellers;
    private ReactivateListener listener;

    public interface ReactivateListener {
        void onReactivate(int oldSellerId);
    }

    public OldSellerAdapter(Context c, List<OldSeller> list, ReactivateListener listener) {
        this.context = c;
        this.sellers = list;
        this.listener = listener;
    }

    @Override
    public int getCount() { return sellers.size(); }
    @Override
    public Object getItem(int p) { return sellers.get(p); }
    @Override
    public long getItemId(int p) { return sellers.get(p).getId(); }

    @Override
    public View getView(int pos, View convertView, ViewGroup parent) {
        if (convertView == null) {
            convertView = LayoutInflater.from(context).inflate(R.layout.item_old_seller, parent, false);
        }

        OldSeller s = sellers.get(pos);
        TextView tvNumber = convertView.findViewById(R.id.tvNumber);
        TextView tvName = convertView.findViewById(R.id.tvName);
        TextView tvDetails = convertView.findViewById(R.id.tvDetails);
        TextView tvBalance = convertView.findViewById(R.id.tvBalance);
        Button btnReactivate = convertView.findViewById(R.id.btnReactivate);

        tvNumber.setText(s.getSellerNumber());
        tvName.setText(s.getName());
        tvDetails.setText("Removed: " + s.getRemovedDate() + " | Session: " + s.getSession());

        double balance = s.getFinalBalance();
        tvBalance.setText("Final Balance: " + String.format("%.2f", balance));
        tvBalance.setTextColor(balance >= 0 ?
            android.graphics.Color.parseColor("#2E7D32") :
            android.graphics.Color.parseColor("#D32F2F"));

        btnReactivate.setOnClickListener(v -> listener.onReactivate(s.getId()));

        return convertView;
    }
}
