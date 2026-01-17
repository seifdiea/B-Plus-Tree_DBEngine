import java.io.*;
import java.util.*;

public class Page implements Serializable{

    private Vector<Tuple> tuples = new Vector<>();
    private static int N = 3;
    private int pageIndex;
    private static int counter=0;
    //private String filePath;
    private String pageName;


    public Page(){
        counter++;
        this.pageIndex = counter;
    }

    public Vector<Tuple> getTuples(){
        return tuples;
    }
    public int getPageIndex(){
        return pageIndex;
    }
    public int getCounter(){
        return counter;
    }
    public String getPageName(){
        return pageName;
    }

    public Page(String pageName){
        counter++;
        this.pageIndex = counter;
       // this.filePath= filePath;
        this.pageName = pageName+counter;
    }

    public void deleteLastTuple() throws IOException {
        tuples.removeElementAt(tuples.size() - 1);
        this.serializePage();
    }

    public void insertTuple(Tuple tuple, String clusteringKey) throws IOException, DBAppException {
        Vector<Tuple> vector = this.getTuples();
            int index = Collections.binarySearch(vector, tuple, new TupleComparator(clusteringKey));
            if (index < 0) {
                index = -(index + 1);
            }
            vector.add(index, tuple);
            System.out.println("Tuple inserted in page: " + pageName);
            this.serializePage(); //DEH SABAB FE HAGAT KETEERRRRRR
    }



    public int getSize(){
        return N;
    }


      @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        for (Tuple tuple : tuples) {
            sb.append(tuple.getTuple()).append(",");
        }
        if (sb.length() > 0) {
            sb.setLength(sb.length() - 1);
        }
        return sb.toString();
    }

    public void serializePage() throws IOException {
        try (ObjectOutputStream outputStream = new ObjectOutputStream(new FileOutputStream(pageName))) {
            outputStream.writeObject(this);
            System.out.println("Page serialized under: " + pageName);
        }
    }

    public static Page deserializePage(String name) throws IOException, ClassNotFoundException {
        try (ObjectInputStream inputStream = new ObjectInputStream(new FileInputStream(name))) {
            return (Page) inputStream.readObject();
        }
    }


    public void deletePage() { //to be tested
        File file = new File(pageName);
        if (file.exists()) {
            file.delete();
        }

    }

    //We still don't know wether we will delete based on index in the Vector<> or the PK
    public void deleteTuple(int index) {
        tuples.remove(index);
        if (tuples.isEmpty()) {
            deletePage(); // Mark the page as empty
        }
    }
}

class Tuple implements Serializable {
    private Hashtable<String, Object> tuple = new Hashtable<>();
    private int pageIndex;



    public Tuple(){

    }
    public Tuple(Hashtable<String, Object> x) {
        tuple = x;
    }

    public Hashtable<String, Object> getTuple(){
        return tuple;
    }



    @Override // TO BE DONE LATER, Step 5 in PDF
    public String toString() {
        StringBuilder res = new StringBuilder();
        for (Map.Entry<String, Object> entry : tuple.entrySet()) {
            Object value = entry.getValue();
            res.append(value.toString()).append(",");
        }
        res.setLength(res.length()-1);
        return res.toString();
    }

    public int getPageIndex() {
        return pageIndex;
    }

    public void setPageIndex(int pageIndex) {
        this.pageIndex = pageIndex;
    }
}

class TupleComparator implements Comparator<Tuple> {
    private String clusteringKey;

    public TupleComparator(String clusteringKey) {
        this.clusteringKey = clusteringKey;
    }

    @Override
    public int compare(Tuple t1, Tuple t2) {
        Object value1 = t1.getTuple().get(clusteringKey);
        Object value2 = t2.getTuple().get(clusteringKey);

        if (value1 instanceof Comparable && value2 instanceof Comparable) {
            @SuppressWarnings("unchecked")
            Comparable<Object> comparableValue1 = (Comparable<Object>) value1;
            return comparableValue1.compareTo(value2);
        } else {
            return 0;
        }
    }
}
