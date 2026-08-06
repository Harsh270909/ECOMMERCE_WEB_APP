package com.ecommerce.project.service;

import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.UUID;



@Service
public class FileServiceImpl implements FileService{

     public String uploadImage(String path, MultipartFile file) throws IOException {

        // file names of current/original file
        String originalFileName=file.getOriginalFilename();


        // generate a unique file name
        String randomId= UUID.randomUUID().toString();
        // mat.jpg -->1234  -->1234.jpg
        String fileName=randomId.concat(originalFileName.substring(originalFileName.lastIndexOf('.')));
        //     /images +"/"+1234.jpg
        String filePath = path + File.separator + fileName;

        //chech if path exist and create

        File folder=new File(path);

        if(!folder.exists())
        {
            folder.mkdir();
        }

        // upload to server

        Files.copy(file.getInputStream(), Paths.get(filePath));

        // returning file

        return fileName;
    }

}
