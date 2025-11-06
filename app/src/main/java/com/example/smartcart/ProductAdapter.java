package com.example.smartcart;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class ProductAdapter extends RecyclerView.Adapter<ProductAdapter.ProductViewHolder> {

    private final List<Product> productList;

    public ProductAdapter(List<Product> products) {
        this.productList = products;
    }

    public static class ProductViewHolder extends RecyclerView.ViewHolder {
        TextView name, quantity, price;

        public ProductViewHolder(View view) {
            super(view);
            name = view.findViewById(R.id.productName);
            quantity = view.findViewById(R.id.productQuantity);
            price = view.findViewById(R.id.productPrice);
        }
    }//

    @NonNull
    @Override
    public ProductViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View itemView = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_product, parent, false);

        return new ProductViewHolder(itemView);
    }

    @Override
    public void onBindViewHolder(@NonNull ProductViewHolder holder, int position) {
        Product p = productList.get(position);
        holder.name.setText(p.name);
        holder.quantity.setText("Qty: " + p.quantity);
        holder.price.setText("Total: $" + p.getTotalPrice());
    }

    @Override
    public int getItemCount() {
        return productList.size();
    }
}
