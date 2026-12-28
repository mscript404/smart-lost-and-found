package lostfound.task;

import javafx.concurrent.Task;
import javafx.scene.image.Image;

import java.io.File;

public class ThumbnailTask extends Task<Image> {
    private final String photoPath;
    private final double targetWidth = 200;

    public ThumbnailTask(String photoPath) {
        this.photoPath = photoPath;
    }

    @Override
    protected Image call() throws Exception {
        if (photoPath == null || photoPath.isBlank()) return null;
        
        File file = new File(photoPath);
        if (!file.exists()) return null;

        Thread.sleep(500); 

        return new Image(file.toURI().toString(), targetWidth, 0, true, true);
    }
}