package com.milkledger;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.TextView;
import java.util.List;

public class SellerAdapter extends BaseAdapter {
    private Context context;
    private List<Seller> sellers;
    private String mode;
    private SellerActionListener listener;

    public interface SellerActionListener {
        void onViewReport(int sellerId);
        void onRemove(int sellerId);
        void onEditPrice(int sellerId, double currentPrice);
    }

    public SellerAdapter(Context c, List<Seller> list, String mode,
                         SellerActionListener listener) {
        this.context = c;
        this.sellers = list;
        this.mode = mode;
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
            convertView = LayoutInflater.from(context).inflate(R.layout.item_seller, parent, false);
        }

        Seller s = sellers.get(pos);
        TextView tvNumber = convertView.findViewById(R.id.tvNumber);
        TextView tvName = convertView.findViewById(R.id.tvName);
        TextView tvPhone = convertView.findViewById(R.id.tvPhone);
        TextView tvPrice = convertView.findViewById(R.id.tvPrice);
        Button btnAction1 = convertView.findViewById(R.id.btnAction1);
        Button btnAction2 = convertView.findViewById(R.id.btnAction2);

        tvNumber.setText(s.getSellerNumber());
        tvName.setText(s.getName());
        tvPhone.setText(s.getPhone() + " | " + s.getRemarks());
        tvPrice.setText("Rate: " + s.getPricePerLiter() + "/L");

        if ("remove".equals(mode)) {
            btnAction1.setText("Remove");
            btnAction1.setOnClickListener(v -> listener.onRemove(s.getId()));
            btnAction2.setText("Edit Price");
            btnAction2.setOnClickListener(v -> listener.onEditPrice(s.getId(), s.getPricePerLiter()));
        } else {
            btnAction1.setText("Report");
            btnAction1.setOnClickListener(v -> listener.onViewReport(s.getId()));
            btnAction2.setText("Edit Price");
            btnAction2.setOnClickListener(v -> listener.onEditPrice(s.getId(), s.getPricePerLiter()));
        }

        return convertView;
    }
}
