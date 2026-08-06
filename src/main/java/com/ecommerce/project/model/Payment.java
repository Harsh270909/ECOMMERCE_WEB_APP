package com.ecommerce.project.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.*;

@Entity
@Table(name = "payments")
@Data
@AllArgsConstructor
@NoArgsConstructor
public class Payment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long paymentId;

    @OneToOne(mappedBy = "payment",cascade = {CascadeType.PERSIST,CascadeType.MERGE})
    private Order order;

    @NotBlank
    @Size(min = 4,message = "Payment method must contains at least 4 characters")
    private String paymentMethod;

    // why pg because this is coming from payment gateway
    private String pgPaymentId;

    private String pgStatus;

    private String pgResponseMessage;

    private String pgName;

    // we use this to create Payment object quickly without having information about the order
    public Payment(String paymentMethod,String pgPaymentId,String pgStatus,String pgResponseMessage,String pgName)
    {
        this.paymentMethod=paymentMethod;
        this.pgPaymentId=pgPaymentId;
        this.pgStatus=pgStatus;
        this.pgResponseMessage=pgResponseMessage;
        this.pgName=pgName;
    }

}