package com.akhil.lld.cache.policy;

/**
 * Minimal doubly linked list with sentinel head and tail nodes.
 * Every operation is O(1) because callers keep a reference to the node they want to move or remove.
 */
final class DoublyLinkedList<E> {

    static final class Node<E> {
        private final E value;
        private Node<E> previous;
        private Node<E> next;

        private Node(E value) {
            this.value = value;
        }

        E value() {
            return value;
        }
    }

    private final Node<E> head = new Node<>(null);
    private final Node<E> tail = new Node<>(null);
    private int size;

    DoublyLinkedList() {
        head.next = tail;
        tail.previous = head;
    }

    Node<E> addLast(E value) {
        Node<E> node = new Node<>(value);
        linkBeforeTail(node);
        size++;
        return node;
    }

    void moveToLast(Node<E> node) {
        unlink(node);
        linkBeforeTail(node);
    }

    void remove(Node<E> node) {
        unlink(node);
        size--;
    }

    /**
     * @return the first node, or null when the list is empty
     */
    Node<E> first() {
        return size == 0 ? null : head.next;
    }

    int size() {
        return size;
    }

    private void linkBeforeTail(Node<E> node) {
        node.previous = tail.previous;
        node.next = tail;
        tail.previous.next = node;
        tail.previous = node;
    }

    private void unlink(Node<E> node) {
        node.previous.next = node.next;
        node.next.previous = node.previous;
        node.previous = null;
        node.next = null;
    }
}
