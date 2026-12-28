import SwiftUI
import UIKit

/// Ảnh chụm để phóng, chạm đúp để phóng/thu. Dùng UIScrollView nên khi chưa phóng,
/// thao tác vuốt ngang vẫn chuyển sang ảnh kế tiếp.
struct ZoomableImage: UIViewRepresentable {
    let image: CGImage
    let label: String

    func makeCoordinator() -> Coordinator { Coordinator() }

    func makeUIView(context: Context) -> ZoomScrollView {
        let view = ZoomScrollView()
        view.delegate = context.coordinator
        view.maximumZoomScale = 6
        view.showsHorizontalScrollIndicator = false
        view.showsVerticalScrollIndicator = false
        view.contentInsetAdjustmentBehavior = .never
        view.imageView.contentMode = .scaleAspectFit
        view.imageView.isAccessibilityElement = true
        view.imageView.accessibilityTraits = .image
        view.addSubview(view.imageView)
        let doubleTap = UITapGestureRecognizer(target: context.coordinator, action: #selector(Coordinator.doubleTapped))
        doubleTap.numberOfTapsRequired = 2
        view.addGestureRecognizer(doubleTap)
        return view
    }

    func updateUIView(_ view: ZoomScrollView, context: Context) {
        view.imageView.image = UIImage(cgImage: image)
        view.imageView.accessibilityLabel = label
    }

    final class ZoomScrollView: UIScrollView {
        let imageView = UIImageView()
        private var laidOutSize = CGSize.zero

        override func layoutSubviews() {
            super.layoutSubviews()
            guard bounds.size != laidOutSize else { return }
            laidOutSize = bounds.size
            zoomScale = 1
            imageView.frame = CGRect(origin: .zero, size: bounds.size)
            contentSize = bounds.size
        }
    }

    final class Coordinator: NSObject, UIScrollViewDelegate {
        func viewForZooming(in scrollView: UIScrollView) -> UIView? {
            (scrollView as? ZoomScrollView)?.imageView
        }

        @objc func doubleTapped(_ gesture: UITapGestureRecognizer) {
            guard let view = gesture.view as? ZoomScrollView else { return }
            if view.zoomScale > 1 {
                view.setZoomScale(1, animated: true)
            } else {
                let point = gesture.location(in: view.imageView)
                let size = CGSize(width: view.bounds.width / 3, height: view.bounds.height / 3)
                view.zoom(to: CGRect(x: point.x - size.width / 2, y: point.y - size.height / 2, width: size.width, height: size.height), animated: true)
            }
        }
    }
}
