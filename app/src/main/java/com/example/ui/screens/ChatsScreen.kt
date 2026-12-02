package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.ChatMessage
import com.example.model.ChatThread
import com.example.model.UiState
import com.example.util.formatRupees
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun ChatsScreen(
  currentUserId: String,
  chatsState: UiState<List<ChatThread>>,
  selectedChatId: String?,
  messagesState: UiState<List<ChatMessage>>,
  onSelectChat: (String?) -> Unit,
  onSendMessage: (ChatThread, String, () -> Unit) -> Unit,
  onExploreClick: () -> Unit,
) {
  when (chatsState) {
    is UiState.Loading -> {
      Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator()
      }
    }

    is UiState.Error -> {
      Box(
        modifier = Modifier
          .fillMaxSize()
          .padding(24.dp),
        contentAlignment = Alignment.Center,
      ) {
        Surface(
          color = MaterialTheme.colorScheme.errorContainer,
          shape = MaterialTheme.shapes.medium,
        ) {
          Text(
            text = chatsState.message,
            color = MaterialTheme.colorScheme.onErrorContainer,
            modifier = Modifier.padding(16.dp),
          )
        }
      }
    }

    is UiState.Success -> {
      val threads = chatsState.data
      val activeThread = threads.firstOrNull { it.id == selectedChatId }

      BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWide = maxWidth >= 720.dp

        if (isWide) {
          Row(
            modifier = Modifier
              .fillMaxSize()
              .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
          ) {
            ThreadListPane(
              currentUserId = currentUserId,
              threads = threads,
              selectedChatId = selectedChatId,
              onSelectChat = { onSelectChat(it) },
              onExploreClick = onExploreClick,
              modifier = Modifier
                .width(320.dp)
                .fillMaxHeight(),
            )
            ConversationPane(
              currentUserId = currentUserId,
              thread = activeThread,
              messagesState = messagesState,
              showBackButton = false,
              onBack = {},
              onSendMessage = onSendMessage,
              modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
            )
          }
        } else {
          if (activeThread != null) {
            BackHandler { onSelectChat(null) }
            ConversationPane(
              currentUserId = currentUserId,
              thread = activeThread,
              messagesState = messagesState,
              showBackButton = true,
              onBack = { onSelectChat(null) },
              onSendMessage = onSendMessage,
              modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            )
          } else {
            ThreadListPane(
              currentUserId = currentUserId,
              threads = threads,
              selectedChatId = selectedChatId,
              onSelectChat = { onSelectChat(it) },
              onExploreClick = onExploreClick,
              modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            )
          }
        }
      }
    }
  }
}

@Composable
private fun ThreadListPane(
  currentUserId: String,
  threads: List<ChatThread>,
  selectedChatId: String?,
  onSelectChat: (String) -> Unit,
  onExploreClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(20.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
  ) {
    Column(modifier = Modifier.fillMaxSize()) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .background(MaterialTheme.colorScheme.surfaceVariant)
          .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(
          imageVector = Icons.Rounded.Lock,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.secondary,
          modifier = Modifier.size(18.dp),
        )
        Text(
          text = "Private Conversations",
          style = MaterialTheme.typography.titleSmall,
        )
      }

      if (threads.isEmpty()) {
        Box(
          modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
          contentAlignment = Alignment.Center,
        ) {
          Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Text(
              text = "No private chats yet",
              style = MaterialTheme.typography.titleMedium,
            )
            Text(
              text = "Open any campus listing and tap Message Seller Privately to start a conversation.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            androidx.compose.material3.OutlinedButton(
              onClick = onExploreClick,
              shape = RoundedCornerShape(14.dp),
            ) {
              Text("Browse Listings")
            }
          }
        }
      } else {
        LazyColumn(
          modifier = Modifier.fillMaxSize(),
          contentPadding = PaddingValues(bottom = 16.dp),
        ) {
          items(threads, key = { it.id }) { thread ->
            val isBuyer = thread.buyerId == currentUserId
            val otherName = if (isBuyer) thread.sellerName else thread.buyerName
            val isSelected = thread.id == selectedChatId

            Column(
              modifier = Modifier
                .fillMaxWidth()
                .background(
                  if (isSelected) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
                  else MaterialTheme.colorScheme.surface
                )
                .clickable { onSelectChat(thread.id) }
                .padding(horizontal = 16.dp, vertical = 14.dp)
                .testTag("chat_thread_${thread.id}"),
              verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = otherName,
                  style = MaterialTheme.typography.titleSmall,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                  modifier = Modifier.weight(1f),
                )
                Text(
                  text = formatRupees(thread.listingPrice),
                  style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                  color = MaterialTheme.colorScheme.primary,
                )
              }
              Text(
                text = thread.listingTitle,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.secondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text = thread.lastMessageText.ifBlank { "Tap to start private chat" },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
          }
        }
      }
    }
  }
}

@Composable
private fun ConversationPane(
  currentUserId: String,
  thread: ChatThread?,
  messagesState: UiState<List<ChatMessage>>,
  showBackButton: Boolean,
  onBack: () -> Unit,
  onSendMessage: (ChatThread, String, () -> Unit) -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier.imePadding(),
    shape = RoundedCornerShape(20.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
  ) {
    if (thread == null) {
      Box(
        modifier = Modifier
          .fillMaxSize()
          .padding(24.dp),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = "Select a private conversation to view messages.",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      return@Surface
    }

    val otherName = if (thread.buyerId == currentUserId) thread.sellerName else thread.buyerName
    var draft by rememberSaveable(thread.id) { mutableStateOf("") }
    val listState = rememberLazyListState()

    Column(modifier = Modifier.fillMaxSize()) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .background(MaterialTheme.colorScheme.surfaceVariant)
          .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        if (showBackButton) {
          IconButton(
            onClick = onBack,
            modifier = Modifier.testTag("chat_back_button"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
              contentDescription = "Back to conversations",
            )
          }
        }
        Icon(
          imageVector = Icons.Rounded.Lock,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.secondary,
          modifier = Modifier.size(18.dp),
        )
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = otherName,
            style = MaterialTheme.typography.titleSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = thread.listingTitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.secondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        Surface(
          shape = CircleShape,
          color = MaterialTheme.colorScheme.primaryContainer,
        ) {
          Text(
            text = formatRupees(thread.listingPrice),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
          )
        }
      }

      Box(
        modifier = Modifier
          .weight(1f)
          .fillMaxWidth(),
      ) {
        when (messagesState) {
          is UiState.Loading -> {
            CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
          }
          is UiState.Error -> {
            Text(
              text = messagesState.message,
              color = MaterialTheme.colorScheme.error,
              modifier = Modifier
                .align(Alignment.Center)
                .padding(16.dp),
            )
          }
          is UiState.Success -> {
            val msgs = messagesState.data
            LaunchedEffect(msgs.size) {
              if (msgs.isNotEmpty()) {
                listState.animateScrollToItem(msgs.size - 1)
              }
            }
            if (msgs.isEmpty()) {
              Text(
                text = "Private chat between you and $otherName. Say hello!",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                  .align(Alignment.Center)
                  .padding(24.dp),
              )
            } else {
              LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                items(msgs, key = { it.id }) { msg ->
                  val isMine = msg.senderId == currentUserId
                  val timeLabel = msg.createdAt?.toDate()?.let {
                    SimpleDateFormat("h:mm a", Locale.getDefault()).format(it)
                  } ?: "Sending…"

                  Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = if (isMine) Alignment.CenterEnd else Alignment.CenterStart,
                  ) {
                    Surface(
                      shape = RoundedCornerShape(
                        topStart = 16.dp,
                        topEnd = 16.dp,
                        bottomStart = if (isMine) 16.dp else 4.dp,
                        bottomEnd = if (isMine) 4.dp else 16.dp,
                      ),
                      color = if (isMine) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                      modifier = Modifier.widthIn(max = 300.dp),
                    ) {
                      Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                        Text(
                          text = msg.text,
                          style = MaterialTheme.typography.bodyMedium,
                          color = if (isMine) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                          text = timeLabel,
                          style = MaterialTheme.typography.labelSmall,
                          color = (if (isMine) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant).copy(alpha = 0.75f),
                          modifier = Modifier.align(Alignment.End),
                        )
                      }
                    }
                  }
                }
              }
            }
          }
        }
      }

      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        OutlinedTextField(
          value = draft,
          onValueChange = { if (it.length <= 500) draft = it },
          modifier = Modifier
            .weight(1f)
            .testTag("chat_message_input"),
          placeholder = { Text("Write a private message…") },
          singleLine = true,
          shape = CircleShape,
          colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = MaterialTheme.colorScheme.outline,
          ),
        )
        Surface(
          onClick = {
            val trimmed = draft.trim()
            if (trimmed.isNotEmpty()) {
              onSendMessage(thread, trimmed) { draft = "" }
            }
          },
          enabled = draft.isNotBlank(),
          shape = CircleShape,
          color = if (draft.isNotBlank()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
          modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .testTag("send_message_button"),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = Icons.AutoMirrored.Rounded.Send,
              contentDescription = "Send message",
              tint = if (draft.isNotBlank()) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    }
  }
}
