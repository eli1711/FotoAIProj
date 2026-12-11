package studio.photoai.projects.domain;

import java.time.*;
import java.util.UUID;

public record Project(UUID id,UUID ownerId,String name,String description,LocalDate eventDate,String category,
    UUID sourceRef,ExportOptions exportSettings,String status,long revision,Instant createdAt,Instant updatedAt) {
    public record ExportOptions(String format,int quality,Integer maxWidth,Integer maxHeight,boolean removeGps) {
        public ExportOptions {
            if(!java.util.Set.of("JPEG","PNG","TIFF").contains(format) || quality<1 || quality>100 ||
                (maxWidth!=null && (maxWidth<1 || maxWidth>100000)) || (maxHeight!=null && (maxHeight<1 || maxHeight>100000)))
                throw new IllegalArgumentException("Invalid export options");
        }
        public static ExportOptions defaults() {return new ExportOptions("JPEG",90,null,null,true);}
    }
    public record Draft(String name,String description,LocalDate eventDate,String category,UUID sourceRef,ExportOptions exportSettings) {
        public Draft {
            if(name==null || name.isBlank() || name.trim().length()>160 || category==null || category.isBlank() || category.trim().length()>80)
                throw new IllegalArgumentException("Invalid project fields");
            name=name.trim(); category=category.trim(); description=description==null?"":description.trim();
            if(description.length()>4000) throw new IllegalArgumentException("Invalid project description");
            exportSettings=exportSettings==null?ExportOptions.defaults():exportSettings;
        }
    }
}

