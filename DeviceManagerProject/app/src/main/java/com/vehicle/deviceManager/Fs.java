package com.vehicle.deviceManager;

import android.content.Context;
import android.os.Environment;
import android.os.storage.StorageManager;
import android.os.storage.StorageVolume;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/* JADX INFO: renamed from: com.vehicle.deviceManager.Fs */
/* JADX INFO: loaded from: classes.dex */
public final class Fs {

    /* JADX INFO: renamed from: com.vehicle.deviceManager.Fs$Vol */
    public static final class Vol {
        public final String label;
        public final String path;
        public final boolean removable;
        public final boolean writable;

        Vol(String str, String str2, boolean z, boolean z2) {
            this.label = str;
            this.path = str2;
            this.removable = z;
            this.writable = z2;
        }
    }

    private Fs() {
    }

    public static String internalRoot() {
        try {
            File externalStorageDirectory = Environment.getExternalStorageDirectory();
            return externalStorageDirectory != null ? externalStorageDirectory.getAbsolutePath() : "/sdcard";
        } catch (Throwable th) {
            return "/sdcard";
        }
    }

    public static List<Vol> removableVolumes(Context context) {
        boolean zCanWrite;
        List<StorageVolume> storageVolumes;
        String strSubstring;
        String strValueOf;
        int iLastIndexOf;
        ArrayList arrayList = new ArrayList();
        ArrayList<String> arrayList2 = new ArrayList();
        try {
            StorageManager storageManager = (StorageManager) context.getSystemService("storage");
            if (storageManager != null && (storageVolumes = storageManager.getStorageVolumes()) != null) {
                for (StorageVolume storageVolume : storageVolumes) {
                    if (storageVolume != null && storageVolume.isRemovable()) {
                        try {
                            Object objInvoke = StorageVolume.class.getMethod("getUuid", new Class[0]).invoke(storageVolume, new Object[0]);
                            strSubstring = objInvoke != null ? String.valueOf(objInvoke) : null;
                        } catch (Throwable th) {
                            strSubstring = null;
                        }
                        if (strSubstring == null || strSubstring.length() == 0 || "null".equals(strSubstring)) {
                            try {
                                Object objInvoke2 = StorageVolume.class.getMethod("getPath", new Class[0]).invoke(storageVolume, new Object[0]);
                                if (objInvoke2 != null && (iLastIndexOf = (strValueOf = String.valueOf(objInvoke2)).lastIndexOf(47)) >= 0) {
                                    strSubstring = strValueOf.substring(iLastIndexOf + 1);
                                }
                            } catch (Throwable th2) {
                            }
                        }
                        if (strSubstring != null && strSubstring.length() > 0 && !"emulated".equals(strSubstring) && !arrayList2.contains(strSubstring)) {
                            arrayList2.add(strSubstring);
                        }
                    }
                }
            }
        } catch (Throwable th3) {
        }
        for (String str : new String[]{"/mnt/media_rw", "/storage"}) {
            File[] fileArrListFiles = new File(str).listFiles();
            if (fileArrListFiles != null) {
                for (File file : fileArrListFiles) {
                    if (file != null && file.isDirectory()) {
                        String name = file.getName();
                        if (!"emulated".equals(name) && !"self".equals(name) && !"enc_emulated".equals(name) && !name.startsWith(".") && !arrayList2.contains(name)) {
                            arrayList2.add(name);
                        }
                    }
                }
            }
        }
        for (String str2 : arrayList2) {
            File file2 = new File("/mnt/media_rw/" + str2);
            File file3 = new File("/storage/" + str2);
            if (file2.isDirectory() && file2.canRead()) {
                zCanWrite = file2.canWrite();
            } else if (!file3.isDirectory() || !file3.canRead()) {
                file2 = null;
                zCanWrite = false;
            } else {
                zCanWrite = file3.canWrite();
                file2 = file3;
            }
            if (file2 != null) {
                arrayList.add(new Vol("U盘 " + str2, file2.getAbsolutePath(), true, zCanWrite));
            }
        }
        return arrayList;
    }

    public static File[] list(File file) {
        File[] fileArrListFiles = file.listFiles();
        if (fileArrListFiles == null) {
            return new File[0];
        }
        ArrayList arrayList = new ArrayList();
        Collections.addAll(arrayList, fileArrListFiles);
        Collections.sort(arrayList, new Comparator<File>() { // from class: com.vehicle.deviceManager.Fs.1
            @Override // java.util.Comparator
            public int compare(File file2, File file3) {
                boolean zIsDirectory = file2.isDirectory();
                if (zIsDirectory != file3.isDirectory()) {
                    return zIsDirectory ? -1 : 1;
                }
                return file2.getName().compareToIgnoreCase(file3.getName());
            }
        });
        return (File[]) arrayList.toArray(new File[0]);
    }

    public static boolean isApk(File file) {
        return file != null && file.isFile() && file.getName().toLowerCase().endsWith(".apk");
    }

    public static boolean isApkName(String str) {
        return str != null && str.toLowerCase().endsWith(".apk");
    }

    public static String size(long j) {
        if (j < 0) {
            return "-";
        }
        if (j < 1024) {
            return j + " B";
        }
        double d = j / 1024.0d;
        if (d < 1024.0d) {
            return String.format("%.0f KB", Double.valueOf(d));
        }
        double d2 = d / 1024.0d;
        if (d2 < 1024.0d) {
            return String.format(d2 < 10.0d ? "%.1f MB" : "%.0f MB", Double.valueOf(d2));
        }
        return String.format("%.2f GB", Double.valueOf(d2 / 1024.0d));
    }

    public static boolean deleteRec(File file) {
        File[] fileArrListFiles;
        if (file == null || !file.exists()) {
            return false;
        }
        if (file.isDirectory() && (fileArrListFiles = file.listFiles()) != null) {
            for (File file2 : fileArrListFiles) {
                deleteRec(file2);
            }
        }
        return file.delete();
    }

    public static File uniqueTarget(File file, String str) {
        File file2 = new File(file, str);
        if (!file2.exists()) {
            return file2;
        }
        String strSubstring = "";
        int iLastIndexOf = str.lastIndexOf(46);
        if (iLastIndexOf > 0) {
            String strSubstring2 = str.substring(0, iLastIndexOf);
            strSubstring = str.substring(iLastIndexOf);
            str = strSubstring2;
        }
        for (int i = 2; i < 1000; i++) {
            File file3 = new File(file, str + " (" + i + ")" + strSubstring);
            if (!file3.exists()) {
                return file3;
            }
        }
        return new File(file, str + "_" + System.currentTimeMillis() + strSubstring);
    }

	public static boolean isSameOrInside(File source, File target) {
		if (source == null || target == null) {
			return true;
		}
    	try {
        	String sourcePath = source.getCanonicalPath();
        	String targetPath = target.getCanonicalPath();
        	String prefix = sourcePath.endsWith(File.separator)
            	    ? sourcePath
            	    : sourcePath + File.separator;

        	return targetPath.equals(sourcePath)
            	    || (source.isDirectory() && targetPath.startsWith(prefix));
    	} catch (Exception e) {
        	// 无法确认路径关系时，按不安全处理，避免误操作。
        	return true;
    	}
	}




    public static boolean copyFile(File file, File file2) throws Throwable {
        FileOutputStream fileOutputStream;
        FileInputStream fileInputStream;
        try {
            fileInputStream = new FileInputStream(file);
            try {
                fileOutputStream = new FileOutputStream(file2);
                try {
                    byte[] bArr = new byte[65536];
                    while (true) {
                        int i = fileInputStream.read(bArr);
                        if (i <= 0) {
                            break;
                        }
                        fileOutputStream.write(bArr, 0, i);
                    }
                    fileOutputStream.flush();
                    if (fileInputStream != null) {
                        try {
                            fileInputStream.close();
                        } catch (Throwable th) {
                        }
                    }
                    if (fileOutputStream != null) {
                        try {
                            fileOutputStream.close();
                        } catch (Throwable th2) {
                        }
                    }
                    return true;
                } catch (Throwable th3) {
                    if (fileInputStream != null) {
                        try {
                            fileInputStream.close();
                        } catch (Throwable th4) {
                        }
                    }
                    if (fileOutputStream != null) {
                        try {
                            fileOutputStream.close();
                        } catch (Throwable th5) {
                        }
                    }
                    return false;
                }
            } catch (Throwable th6) {
                fileOutputStream = null;
            }
        } catch (Throwable th7) {
            fileOutputStream = null;
            fileInputStream = null;
        }
        return false;
    }

    public static boolean copyRec(File file, File file2) {
        if (file == null || file2 == null) {
            return false;
        }
        File file3 = new File(file2, file.getName());
		if (isSameOrInside(file, file3)) {
			return false;
		}
        if (file3.exists()) {
            file3 = uniqueTarget(file2, file.getName());
        }
        if (file.isDirectory()) {
            if (!file3.mkdirs()) {
                return false;
            }
            File[] fileArrListFiles = file.listFiles();
            if (fileArrListFiles != null) {
                for (File file4 : fileArrListFiles) {
                    if (!copyRec(file4, file3)) {
                        return false;
                    }
                }
                return true;
            }
            return true;
        }
        try { return copyFile(file, file3); } catch (Throwable t) { return false; }
    }

    public static boolean moveRec(File file, File file2) {
		if (file == null || file2 == null) {
			return false;
		}
        File file3 = new File(file2, file.getName());
		if (isSameOrInside(file, file3)) {
			return false;
		}
        if (file3.exists()) {
            file3 = uniqueTarget(file2, file.getName());
        }
        if (file.renameTo(file3)) {
            return true;
        }
        if (copyRec(file, file2)) {
            return deleteRec(file);
        }
        return false;
    }

    public static boolean probeWritable(File file) {
        try {
            File file2 = new File(file, ".dm_write_test_" + System.currentTimeMillis());
            if (!file2.createNewFile()) {
                return false;
            }
            file2.delete();
            return true;
        } catch (Throwable th) {
            return false;
        }
    }
}
