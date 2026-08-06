package com.ecommerce.project.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;


@Entity
@Data
@NoArgsConstructor
@AllArgsConstructor
@Table(name="roles")
public class Role {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name="role_id")
    private Integer rolrId;

    @ToString.Exclude
    @Enumerated(EnumType.STRING)  // by default if you presisting enum type in DB so is Integer so i can use this method
    @Column(length = 20,name = "role_name")
    private AppRole roleName;


    public Role(AppRole appRole) {
       this.roleName=appRole;
    }
}
