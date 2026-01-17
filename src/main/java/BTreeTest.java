import java.util.ArrayList;



public class BTreeTest {
	public static void main(String[] args) {
		IntArrayBTree tree = new IntArrayBTree();

		//IntegerBTree tree = new IntegerBTree();

		tree.insert(1, 1);
		tree.insert(2,1);
		tree.insert(3,1);
		tree.insert(1,2);
		tree.insert(1,3);
		tree.insert(1,1);



		tree.insert(10,2);
		tree.insert(48,2);
		tree.insert(23,3);
		tree.insert(33,3);
		tree.insert(12,5);

		tree.insert(50,4);

		tree.insert(15,4);
		tree.insert(18,4);
		tree.insert(20,5);
		tree.insert(21,5);
		tree.insert(31,6);
		tree.insert(45,6);
		tree.insert(47,6);
		tree.insert(52,7);

		tree.insert(30,7);

		tree.insert(19,7);
		tree.insert(22,8);
/*
		tree.insert(11);
		tree.insert(13);
		tree.insert(16);
		tree.insert(17);

		tree.insert(1);
		tree.insert(2);
		tree.insert(3);
		tree.insert(4);
		tree.insert(5);
		tree.insert(6);
		tree.insert(7);
		tree.insert(8);
		tree.insert(9);
*/

		tree.print();
		ArrayList<Integer> list = tree.search(1);
		for (int i = 0; i < list.size(); i++) {
			System.out.print(list.get(i) + " ");
		}
		System.out.println();

		tree.remove(1,2);
		tree.print();
		// DBBTreeIterator iterator = new DBBTreeIterator(tree);
		// iterator.print();
    }
}

class IntegerBTree extends BTree<Integer, Integer> {
	public void insert(int key) {
		this.insert(key, key);
	}

	public void remove(int key) {
		this.delete(key, key);
	}
}

