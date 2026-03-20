//> using scala 3.8.2

//> using dep org.llm4s::core:2.1.593
//> using dep com.lihaoyi::pprint::0.9.6

package yolollm

import org.llm4s.config.Llm4sConfig
import org.llm4s.llmconnect.LLMConnect
import org.llm4s.llmconnect.model.UserMessage
import org.llm4s.config.Llm4sConfig
import org.llm4s.llmconnect.LLMConnect
import org.llm4s.llmconnect.model._
import org.slf4j.LoggerFactory
import org.llm4s.llmconnect.LLMClient
import pprint.PPrinter

export YOLOClient.{*, given}

// op run --env-file=.env --no-masking -- scala-cli repl . --repl-init-script 'import yolollm.{*, given}; given clientChat : YOLOClient = yolo'

class YOLOClient(client: LLMClient) {
  var chat : Conversation = Conversation(
    Seq(
      SystemMessage("You are a helpful assistant. Your response will be displayed in a terminal in a scala repl. Keep formatting simple. Stay terse. The 70's rang and they want their formatting back. ")
    )
  )

  def complete(conversation: Conversation): Conversation =
    client.complete(conversation).fold(
      error => throw new RuntimeException(s"LLM completion failed: $error"),
      response =>
        chat = conversation.addMessage(response.message)
        chat
    )
}

object YOLOClient {

  given pp: PPrinter = pprint.copy(
    additionalHandlers = {
      case conv: Conversation =>
        pprint.pprintln("boo")
        val last = conv.lastMessage.map(_.content).getOrElse("<empty>")
        pprint.Tree.Lazy(_ => Iterator(last))
    }
  )

  def yolo: YOLOClient =
    val wrapped = for {
      providerConfig <- Llm4sConfig.provider()
      client <- LLMConnect.getClient(providerConfig)
    } yield
      client
    wrapped.fold(
      error => throw new RuntimeException(s"Failed to create LLM client: $error"),
      client => yolo(client)
    )

  extension (client: LLMClient) {
    def yolo: YOLOClient = YOLOClient(client)
  }

  extension (s: String)(using client: YOLOClient) {
    def chat: Conversation =
      val conversation = client.chat.addMessage(UserMessage(s))
      client.complete(conversation)
  }

  extension (conversation: Conversation)(using client: YOLOClient) {
    def chat(s: String): Conversation =
      val conversation = client.chat.addMessage(UserMessage(s))
      client.complete(conversation.addMessage(UserMessage(s)))
  }
}
