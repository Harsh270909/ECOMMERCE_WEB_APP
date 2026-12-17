package com.ecommerce.project.util.razorpay;

import com.ecommerce.project.model.Cart;
import com.ecommerce.project.model.CartItem;

public final class PriceUtil {

    private PriceUtil() {
    }

    // Cart ka total paise mein, product ke current specialPrice se
    public static long cartAmountInPaise(Cart cart) {
        long paise = 0;
        for (CartItem item : cart.getCartItemList()) {
            long unitPaise = Math.round(item.getProduct().getSpecialPrice() * 100);
            paise += unitPaise * item.getQuantity();
        }
        return paise;
    }
}