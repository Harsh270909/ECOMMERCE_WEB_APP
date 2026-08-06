package com.ecommerce.project.service;

import com.ecommerce.project.expceptions.APIException;
import com.ecommerce.project.expceptions.ResourceNotFoundException;
import com.ecommerce.project.model.Address;
import com.ecommerce.project.model.User;
import com.ecommerce.project.payload.AddressDTO;
import com.ecommerce.project.repositories.AddressRepository;
import com.ecommerce.project.repositories.UserRepository;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class AddressServiceImpl implements AddressService{

    @Autowired
    private ModelMapper modelMapper;

    @Autowired
    private AddressRepository addressRepository;

    @Autowired
    private UserRepository userRepository;


    @Override
    public AddressDTO createAddress(AddressDTO addressDTO, User user) {

        Address address=modelMapper.map(addressDTO,Address.class);

        // getting list of addresses
        List<Address> addressList=user.getAddresses();
        // add new address in list
        addressList.add(address);
        // set updated list in user
        user.setAddresses(addressList);

        address.setUser(user);
        Address savedAddress=addressRepository.save(address);

        AddressDTO savedAddressDTO=modelMapper.map(savedAddress,AddressDTO.class);

        return savedAddressDTO;
    }

    @Override
    public List<AddressDTO> getAllAdresses() {

        List<Address> savedAddresses=addressRepository.findAll();

        if(savedAddresses==null)
        {
            throw new APIException("Addresses not found");
        }

        List<AddressDTO> savedAddressDTOS=savedAddresses.stream().
                map(addess->modelMapper.map(addess,AddressDTO.class))
                .toList();
        return savedAddressDTOS;
    }

    @Override
    public AddressDTO getAddressesById(Long addressId) {

        Address address=addressRepository.findById(addressId)
                .orElseThrow(()->new ResourceNotFoundException("Address","addressId",addressId));

        AddressDTO addressDTO=modelMapper.map(address,AddressDTO.class);
        return addressDTO;
    }

    @Override
    public String deleteAddressesById(Long addressId) {

        Address savedAddress=addressRepository.findById(addressId)
                .orElseThrow(()->new ResourceNotFoundException("Address","addressId",addressId));

        addressRepository.delete(savedAddress);

        User user=savedAddress.getUser();
        user.getAddresses().removeIf(address -> address.getAddressId().equals(addressId));
        userRepository.save(user);

        return "Address Deleted Successfully with addressId "+addressId;
    }

    @Override
    public List<AddressDTO> getUserAddresses(User user) {

        List<Address> addresses=user.getAddresses();

        List<AddressDTO> addressDTOS=addresses.stream()
                .map(address -> modelMapper.map(address,AddressDTO.class)).toList();

        return addressDTOS;
    }

    @Override
    public AddressDTO updateAddressById(AddressDTO addressDTO, Long addressId) {

        Address addressFromDb=addressRepository.findById(addressId)
                .orElseThrow(()->new ResourceNotFoundException("Address","addressId",addressId));

        Address addressFromRequest=modelMapper.map(addressDTO,Address.class);

        addressFromDb.setCity(addressFromRequest.getCity());
        addressFromDb.setPincode(addressFromRequest.getPincode());
        addressFromDb.setCountry(addressFromRequest.getCountry());
        addressFromDb.setState(addressFromRequest.getState());
        addressFromDb.setBuildingName(addressFromRequest.getBuildingName());
        addressFromDb.setStreet(addressFromRequest.getStreet());

        Address updatedAddress=addressRepository.save(addressFromDb);

        AddressDTO newAddressDTO=modelMapper.map(updatedAddress,AddressDTO.class);

        // we need to update User Address List
        User user =addressFromDb.getUser();
        // first delete old address
        user.getAddresses().removeIf(address -> address.getAddressId().equals(addressId));
        user.getAddresses().add(updatedAddress);
        userRepository.save(user);

        return newAddressDTO;

    }
}
