package com.example.bookshelf.ui

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.bookshelf.data.Book
import com.example.bookshelf.databinding.ItemBookBinding

/** Адаптер списка книг (главный экран и избранное). */
class BookAdapter(
    private val onClick: (Book) -> Unit,
) : ListAdapter<Book, BookAdapter.BookViewHolder>(DIFF) {

    class BookViewHolder(val binding: ItemBookBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): BookViewHolder =
        BookViewHolder(ItemBookBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: BookViewHolder, position: Int) {
        val book = getItem(position)
        with(holder.binding) {
            letterText.text = book.title.take(1)
            titleText.text = book.title
            authorText.text = book.author
            metaText.text = buildString {
                append("${book.genre} · ${book.year}")
                if (book.currentPage > 0) append(" · прочитано ${book.progressPercent}%")
            }
            favoriteIcon.visibility = if (book.isFavorite) View.VISIBLE else View.GONE
            root.setOnClickListener { onClick(book) }
        }
    }

    private companion object {
        val DIFF = object : DiffUtil.ItemCallback<Book>() {
            override fun areItemsTheSame(old: Book, new: Book) = old.id == new.id
            override fun areContentsTheSame(old: Book, new: Book) = old == new
        }
    }
}
