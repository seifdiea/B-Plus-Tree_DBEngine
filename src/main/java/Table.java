import java.io.*;
import java.util.*;


public class Table implements Serializable {

    private String tableName;
    private ArrayList<String> pageFilePaths;
    private HashMap<String, ArrayList<ColumnMetadata>> tableMetadata = new HashMap<>();
    private String clusteringKey;
    public Table(String tableName, ArrayList<ColumnMetadata> columnMetadataList) throws IllegalArgumentException {

        if(!checkClusteringKey(columnMetadataList)){
            throw new IllegalArgumentException("There should be only (and at least) one clustering key");
        }

        this.tableName = tableName;
        this.setPageFilePaths(new ArrayList<>());
        tableMetadata.put(tableName, columnMetadataList);

        try {
            saveMetadataToFile("metadata.csv");
            System.out.println("Metadata saved successfully to metadata.csv");
        } catch (IOException e) {
            System.err.println("Error occurred while saving metadata: " + e.getMessage());
        }
    }

    private static boolean checkClusteringKey(ArrayList<ColumnMetadata> columnMetadataList){
        int clusteringKeyCount = 0;
        for (ColumnMetadata columnMetadata : columnMetadataList) {
            if (columnMetadata.isClusteringKey()) {
                clusteringKeyCount++;
                if (clusteringKeyCount > 1) {
                    return false; // More than one clustering key found
                }
            }
        }
        return clusteringKeyCount == 1; // Exactly one clustering key found
    }

    public void createPage() throws IOException { // Creates a new page for the table
        Page page = new Page(tableName);
        System.out.println("Creating page with name: " + page.getPageName());  // Debug statement to confirm the page name
        page.serializePage();
        this.insertPage(page.getPageName());
        System.out.println("Page added to pageFilePaths: " + getPageFilePaths());
        this.serializeTable(tableName); //DE EL SABAB FE HAGAT KETEEEERRRRRRRRRRRRRRRRRRR
    }

    public void removePage(Page page) {
        getPageFilePaths().remove(page.getPageName());
    }

    public void saveMetadataToFile(String filePath) throws IOException {
        try (PrintWriter writer = new PrintWriter(new FileWriter(filePath))) {
            writer.println("TableName,ColumnName,ColumnType,ClusteringKey,IndexName,IndexType");
            for (Map.Entry<String, ArrayList<ColumnMetadata>> entry : tableMetadata.entrySet()) {
                String tableName = entry.getKey();
                for (ColumnMetadata columnMetadata : entry.getValue()) {
                    writer.println(tableName + "," +
                            columnMetadata.getColumnName() + "," +
                            columnMetadata.getColumnType() + "," +
                            columnMetadata.isClusteringKey() + "," +
                            columnMetadata.getIndexName() + "," +
                            columnMetadata.getIndexType());
                }
            }
        }
    }

    public int tuplePageIndex(Tuple x) throws IOException, ClassNotFoundException { //Know which pageIndex to insert the tuple into
        ArrayList<Object> minArray = new ArrayList<>();
        if (getPageFilePaths().size()==1){
            return 0;
        } else
        for (int i = 0; i < getPageFilePaths().size(); i++) {
            String pageName = getPageFilePaths().get(i);
            Page page = Page.deserializePage(pageName);
                Object min = page.getTuples().get(0).getTuple().get(clusteringKey);
                minArray.add(min);
      }
        int low = 0;
        int high = minArray.size() - 1;
        Object tupleValue = x.getTuple().get(clusteringKey);
        int insertionIndex = 0;

        if (compare(tupleValue, minArray.get(0)) < 0)
            return 0;

        while (low <= high) {
            int mid = low + (high - low) / 2;
            Object midValue = minArray.get(mid);

            if (compare(tupleValue, midValue) > 0) {
                low = mid + 1;
                insertionIndex = mid;
            } else {
                high = mid - 1;
            }
        }
        return insertionIndex;
    }
    private static int compare(Object obj1, Object obj2) {
        if (obj1 instanceof String && obj2 instanceof String) {
            return ((String) obj1).compareTo((String) obj2);
        } else if (obj1 instanceof Double && obj2 instanceof Double) {
            return Double.compare((Double) obj1, (Double) obj2);
        } else if (obj1 instanceof Integer && obj2 instanceof Integer) {
            return Integer.compare((Integer) obj1, (Integer) obj2);
        } else {
            // If types are not compatible, return 0 (assuming they are equal)
            return 0;
        }
    }

    public static void insertInSortedOrder(ArrayList<Integer> list, int value) {
        int index = Collections.binarySearch(list, value);
        if (index < 0) {
            index = -(index + 1);
        }
        list.add(index, value);
    }

    public void insertPage(String element) {
        int index = Collections.binarySearch(getPageFilePaths(), element, new NumericStringComparator());
        if (index < 0) {
            index = -(index + 1);
        }
        getPageFilePaths().add(index, element);
    }

    public void serializeTable(String fileName) throws IOException {
        try (ObjectOutputStream outputStream = new ObjectOutputStream(new FileOutputStream(fileName))) {
            outputStream.writeObject(this);
            System.out.println("Table serialized under: " + tableName);
        }
    }

    public static Table deserializeTable(String fileName) throws IOException, ClassNotFoundException {
        try (ObjectInputStream inputStream = new ObjectInputStream(new FileInputStream(fileName))) {
            return (Table) inputStream.readObject();
        }
    }

    public String getTableName() {
        return tableName;
    }

    public int getPageCount() {
        return getPageFilePaths().size();
    }

    public ArrayList<String> getPageFilePaths() {
        return pageFilePaths;
    }

    public String getClusteringKey() {
        return clusteringKey;
    }

    public void setClusteringKey(String clusteringKey) {
        this.clusteringKey = clusteringKey;
    }

    public void setPageFilePaths(ArrayList<String> pageFilePaths) {
        this.pageFilePaths = pageFilePaths;
    }
}

class ColumnMetadata implements Serializable {
    private String columnName;
    private String columnType;
    private boolean clusteringKey;
    private String indexName;
    private String indexType;

    public ColumnMetadata(String columnName, String columnType, boolean clusteringKey, String indexName) {
        this.columnName = columnName;
        this.columnType = columnType;
        this.clusteringKey = clusteringKey;
        this.indexName = indexName;
        if(indexName ==null || indexName == "null") indexType=null;
        else indexType ="B+tree";
    }
    public ColumnMetadata(String columnName, String columnType, boolean clusteringKey) {
        this.columnName = columnName;
        this.columnType = columnType;
        this.clusteringKey = clusteringKey;
        this.indexName = null;
        indexType = null;
    }


    public String getColumnName() {
        return columnName;
    }

    public String getColumnType() {
        return columnType;
    }

    public boolean isClusteringKey() {
        return clusteringKey;
    }

    public String getIndexName() {
        return indexName;
    }

    public String getIndexType() {
        return indexType;
    }
}
class NumericStringComparator implements Comparator<String> {
    @Override
    public int compare(String s1, String s2) {
        String numericPart1 = s1.replaceAll("\\D+", "");
        String numericPart2 = s2.replaceAll("\\D+", "");
        return Integer.compare(Integer.parseInt(numericPart1), Integer.parseInt(numericPart2));
    }
}